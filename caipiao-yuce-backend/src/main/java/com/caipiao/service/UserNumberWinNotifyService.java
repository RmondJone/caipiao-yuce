package com.caipiao.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.caipiao.domain.dto.push.PushChannelResultDto;
import com.caipiao.domain.dto.push.PushWinNumberDto;
import com.caipiao.domain.entity.LotteryDraw;
import com.caipiao.domain.entity.UserNumber;
import com.caipiao.lottery.LotteryRuleService;
import com.caipiao.lottery.LotteryType;
import com.caipiao.lottery.PrizeJudgeResult;
import com.caipiao.mapper.UserNumberMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserNumberWinNotifyService {

    private static final int MAX_RESULT_LENGTH = 500;
    private static final int WIN_NOTIFY_PENDING = 0;
    private static final int WIN_NOTIFY_SUCCESS = 1;
    private static final int WIN_NOTIFY_NONE = 2;

    private final UserNumberMapper userNumberMapper;
    private final LotteryDrawService lotteryDrawService;
    private final LotteryRuleService lotteryRuleService;
    private final PushConfigService pushConfigService;
    private final PushSenderService pushSenderService;
    private final PushMessageBuilder pushMessageBuilder;

    // 注释：开奖同步完成后核验号码簿号码是否中奖，中奖则通过已配置渠道推送通知
    // 时间：2026/12/31 00:30
    public void checkAndNotify(String lotteryTypeCode) {
        LotteryType type;
        try {
            type = LotteryType.fromCode(lotteryTypeCode);
        } catch (Exception e) {
            log.warn("号码簿中奖核验忽略非法彩种: {}", lotteryTypeCode);
            return;
        }
        List<UserNumber> numbers = userNumberMapper.selectList(
                new LambdaQueryWrapper<UserNumber>()
                        .eq(UserNumber::getLotteryType, type.getCode())
                        .orderByAsc(UserNumber::getId));
        if (numbers == null || numbers.isEmpty()) {
            return;
        }
        LotteryDraw latestDraw = lotteryDrawService.getLatestEntity(type);
        Map<String, List<PushWinNumberDto>> winsByIssue = new LinkedHashMap<>();
        Map<String, List<Long>> winIdsByIssue = new LinkedHashMap<>();
        for (UserNumber number : numbers) {
            evaluateNumber(type, number, latestDraw, winsByIssue, winIdsByIssue);
        }
        for (Map.Entry<String, List<PushWinNumberDto>> entry : winsByIssue.entrySet()) {
            notifyIssueWins(type, entry.getKey(), entry.getValue(), winIdsByIssue.get(entry.getKey()));
        }
    }

    // 注释：核验单条号码簿记录，未中奖直接落库状态，中奖延迟到通知完成后落库
    // 时间：2026/12/31 00:30
    private void evaluateNumber(
            LotteryType type,
            UserNumber number,
            LotteryDraw latestDraw,
            Map<String, List<PushWinNumberDto>> winsByIssue,
            Map<String, List<Long>> winIdsByIssue
    ) {
        LotteryDraw draw = resolveDraw(type, number, latestDraw);
        if (draw == null) {
            return;
        }
        boolean alreadyChecked = draw.getIssue().equals(number.getLastCheckedIssue());
        if (alreadyChecked) {
            boolean pendingRetry = number.getWon() != null && number.getWon() == 1
                    && number.getWinNotified() != null && number.getWinNotified() == WIN_NOTIFY_PENDING;
            if (!pendingRetry) {
                return;
            }
        }
        List<Integer> front = lotteryRuleService.fromCsv(number.getFrontNumbers());
        List<Integer> back = lotteryRuleService.fromCsv(number.getBackNumbers());
        List<Integer> drawFront = lotteryRuleService.fromCsv(draw.getFrontNumbers());
        List<Integer> drawBack = lotteryRuleService.fromCsv(draw.getBackNumbers());
        PrizeJudgeResult judge = lotteryRuleService.judge(type, front, back, drawFront, drawBack);
        LocalDateTime now = LocalDateTime.now();

        if (!judge.isWon()) {
            updateCheckedState(number.getId(), draw.getIssue(), judge, now, WIN_NOTIFY_NONE, "未中奖，无需通知");
            return;
        }
        PushWinNumberDto win = PushWinNumberDto.builder()
                .numberId(number.getId())
                .lotteryType(type.getCode())
                .lotteryTypeName(type.getDisplayName())
                .issue(draw.getIssue())
                .drawDate(draw.getDrawDate() != null ? draw.getDrawDate().toString() : null)
                .frontNumbers(front)
                .backNumbers(back)
                .drawFrontNumbers(drawFront)
                .drawBackNumbers(drawBack)
                .matchedFrontCount(judge.getMatchedFront())
                .matchedBackCount(judge.getMatchedBack())
                .prizeLevel(judge.getPrizeLevel())
                .prizeRule(judge.getPrizeRule())
                .note(number.getNote())
                .build();
        winsByIssue.computeIfAbsent(draw.getIssue(), key -> new ArrayList<>()).add(win);
        winIdsByIssue.computeIfAbsent(draw.getIssue(), key -> new ArrayList<>()).add(number.getId());
    }

    private LotteryDraw resolveDraw(LotteryType type, UserNumber number, LotteryDraw latestDraw) {
        if (number.getIssue() != null && !number.getIssue().isBlank()) {
            return lotteryDrawService.getByIssue(type, number.getIssue().trim());
        }
        return latestDraw;
    }

    // 注释：将同一期号的号码簿中奖记录通过已配置的推送渠道发送通知
    // 时间：2026/12/31 00:30
    private void notifyIssueWins(LotteryType type, String issue, List<PushWinNumberDto> wins, List<Long> ids) {
        LocalDateTime now = LocalDateTime.now();
        List<String> channels = pushConfigService.getConfiguredChannels();
        if (channels.isEmpty()) {
            for (Long id : ids) {
                updateWinNotify(id, issue, WIN_NOTIFY_NONE, "未配置可用的推送渠道 (钉钉/飞书 Webhook)", now);
            }
            log.info("号码簿中奖但未配置推送渠道: type={}, issue={}, winCount={}", type.getCode(), issue, wins.size());
            return;
        }
        String title = pushMessageBuilder.buildNumberWinTitle(type.getDisplayName(), issue);
        List<PushChannelResultDto> channelResults = new ArrayList<>();
        for (String channel : channels) {
            String markdown = pushMessageBuilder.buildNumberWinMarkdown(wins, channel);
            channelResults.add(sendToChannel(channel, title, markdown));
        }
        boolean anySuccess = channelResults.stream().anyMatch(item -> Boolean.TRUE.equals(item.getSuccess()));
        String summary = buildNotifySummary(channelResults);
        int notifyStatus = anySuccess ? WIN_NOTIFY_SUCCESS : WIN_NOTIFY_PENDING;
        for (Long id : ids) {
            updateWinNotify(id, issue, notifyStatus, summary, now);
        }
        log.info("号码簿中奖通知发送完成: type={}, issue={}, winCount={}, success={}, summary={}",
                type.getCode(), issue, wins.size(), anySuccess, summary);
    }

    private PushChannelResultDto sendToChannel(String channel, String title, String markdown) {
        String webhook = pushConfigService.getChannelWebhook(channel);
        String secret = pushConfigService.getChannelSecret(channel);
        if (PushConfigService.CHANNEL_DINGTALK.equals(channel)) {
            return pushSenderService.sendDingTalk(webhook, secret, title, markdown);
        }
        return pushSenderService.sendFeishu(webhook, secret, title, markdown);
    }

    private String buildNotifySummary(List<PushChannelResultDto> channelResults) {
        StringBuilder builder = new StringBuilder("中奖通知：");
        for (int i = 0; i < channelResults.size(); i++) {
            PushChannelResultDto item = channelResults.get(i);
            if (i > 0) {
                builder.append("；");
            }
            builder.append(item.getDisplayName()).append(Boolean.TRUE.equals(item.getSuccess()) ? "成功" : "失败");
            if (!Boolean.TRUE.equals(item.getSuccess()) && item.getMessage() != null) {
                builder.append("(").append(item.getMessage()).append(")");
            }
        }
        return builder.toString();
    }

    private void updateCheckedState(Long id, String issue, PrizeJudgeResult judge, LocalDateTime now,
                                    int winNotified, String notifyResult) {
        UserNumber update = new UserNumber();
        update.setId(id);
        update.setLastCheckedIssue(issue);
        update.setWon(judge.isWon() ? 1 : 0);
        update.setPrizeLevel(judge.isWon() ? judge.getPrizeLevel() : null);
        update.setWinNotified(winNotified);
        update.setWinNotifyResult(truncate(notifyResult));
        update.setWinCheckedTime(now);
        userNumberMapper.updateById(update);
    }

    private void updateWinNotify(Long id, String issue, int winNotified, String notifyResult, LocalDateTime now) {
        UserNumber update = new UserNumber();
        update.setId(id);
        update.setLastCheckedIssue(issue);
        update.setWon(1);
        update.setWinNotified(winNotified);
        update.setWinNotifyResult(truncate(notifyResult));
        update.setWinCheckedTime(now);
        userNumberMapper.updateById(update);
    }

    private String truncate(String value) {
        if (value == null || value.length() <= MAX_RESULT_LENGTH) {
            return value;
        }
        return value.substring(0, MAX_RESULT_LENGTH);
    }
}
