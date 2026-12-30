package com.caipiao.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.caipiao.domain.dto.push.PushChannelResultDto;
import com.caipiao.domain.dto.push.PushWinRecordDto;
import com.caipiao.domain.entity.LotteryDraw;
import com.caipiao.domain.entity.PredictionRecord;
import com.caipiao.lottery.LotteryRuleService;
import com.caipiao.lottery.LotteryType;
import com.caipiao.lottery.PrizeJudgeResult;
import com.caipiao.mapper.PredictionRecordMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class PredictionWinNotifyService {

    private static final int MAX_CHECK_RECORDS = 2000;
    private static final int MAX_RESULT_LENGTH = 500;
    private static final int WIN_NOTIFY_PENDING = 0;
    private static final int WIN_NOTIFY_SUCCESS = 1;
    private static final int WIN_NOTIFY_NONE = 2;

    private final PredictionRecordMapper predictionRecordMapper;
    private final LotteryDrawService lotteryDrawService;
    private final LotteryRuleService lotteryRuleService;
    private final PushConfigService pushConfigService;
    private final PushSenderService pushSenderService;
    private final PushMessageBuilder pushMessageBuilder;

    // 注释：开奖同步完成后核验预测是否中奖，中奖则通过已配置渠道推送通知
    // 时间：2026/12/30 23:45
    public void checkAndNotify(String lotteryTypeCode) {
        LotteryType type;
        try {
            type = LotteryType.fromCode(lotteryTypeCode);
        } catch (Exception e) {
            log.warn("中奖核验忽略非法彩种: {}", lotteryTypeCode);
            return;
        }
        List<PredictionRecord> records = loadPendingRecords(type);
        if (records.isEmpty()) {
            return;
        }
        Map<String, LotteryDraw> drawMap = loadDrawMap(type, records);
        Map<String, List<PushWinRecordDto>> winsByIssue = new LinkedHashMap<>();
        Map<String, List<Long>> winRecordIdsByIssue = new LinkedHashMap<>();
        for (PredictionRecord record : records) {
            LotteryDraw draw = drawMap.get(record.getTargetIssue());
            if (draw == null) {
                continue;
            }
            evaluateRecord(type, record, draw, winsByIssue, winRecordIdsByIssue);
        }
        for (Map.Entry<String, List<PushWinRecordDto>> entry : winsByIssue.entrySet()) {
            notifyIssueWins(type, entry.getKey(), entry.getValue(), winRecordIdsByIssue.get(entry.getKey()));
        }
    }

    // 注释：查询待核验或中奖待通知的预测记录
    // 时间：2026/12/30 23:45
    private List<PredictionRecord> loadPendingRecords(LotteryType type) {
        List<PredictionRecord> records = predictionRecordMapper.selectList(
                new LambdaQueryWrapper<PredictionRecord>()
                        .eq(PredictionRecord::getLotteryType, type.getCode())
                        .and(wrapper -> wrapper
                                .eq(PredictionRecord::getWinChecked, 0)
                                .or(inner -> inner
                                        .eq(PredictionRecord::getWon, 1)
                                        .eq(PredictionRecord::getWinNotified, WIN_NOTIFY_PENDING)))
                        .orderByAsc(PredictionRecord::getId)
                        .last("LIMIT " + MAX_CHECK_RECORDS));
        return records == null ? new ArrayList<>() : records;
    }

    // 注释：加载预测目标期号对应的开奖数据
    // 时间：2026/12/30 23:45
    private Map<String, LotteryDraw> loadDrawMap(LotteryType type, List<PredictionRecord> records) {
        Set<String> issues = new LinkedHashSet<>();
        for (PredictionRecord record : records) {
            if (record.getTargetIssue() != null && !record.getTargetIssue().isBlank()) {
                issues.add(record.getTargetIssue().trim());
            }
        }
        Map<String, LotteryDraw> drawMap = new LinkedHashMap<>();
        for (String issue : issues) {
            LotteryDraw draw = lotteryDrawService.getByIssue(type, issue);
            if (draw != null) {
                drawMap.put(issue, draw);
            }
        }
        return drawMap;
    }

    // 注释：单条预测记录的中奖核验与状态保存
    // 时间：2026/12/30 23:45
    private void evaluateRecord(
            LotteryType type,
            PredictionRecord record,
            LotteryDraw draw,
            Map<String, List<PushWinRecordDto>> winsByIssue,
            Map<String, List<Long>> winRecordIdsByIssue
    ) {
        List<Integer> predictFront = lotteryRuleService.fromCsv(record.getFrontNumbers());
        List<Integer> predictBack = lotteryRuleService.fromCsv(record.getBackNumbers());
        List<Integer> drawFront = lotteryRuleService.fromCsv(draw.getFrontNumbers());
        List<Integer> drawBack = lotteryRuleService.fromCsv(draw.getBackNumbers());
        PrizeJudgeResult judge = lotteryRuleService.judge(type, predictFront, predictBack, drawFront, drawBack);
        LocalDateTime now = LocalDateTime.now();

        if (!judge.isWon()) {
            updateRecord(record.getId(), judge, now, WIN_NOTIFY_NONE, "未中奖，无需通知");
            return;
        }
        PushWinRecordDto win = PushWinRecordDto.builder()
                .predictionId(record.getId())
                .lotteryType(type.getCode())
                .lotteryTypeName(type.getDisplayName())
                .issue(draw.getIssue())
                .drawDate(draw.getDrawDate() != null ? draw.getDrawDate().toString() : null)
                .frontNumbers(predictFront)
                .backNumbers(predictBack)
                .drawFrontNumbers(drawFront)
                .drawBackNumbers(drawBack)
                .matchedFrontCount(judge.getMatchedFront())
                .matchedBackCount(judge.getMatchedBack())
                .prizeLevel(judge.getPrizeLevel())
                .prizeRule(judge.getPrizeRule())
                .build();
        winsByIssue.computeIfAbsent(draw.getIssue(), key -> new ArrayList<>()).add(win);
        winRecordIdsByIssue.computeIfAbsent(draw.getIssue(), key -> new ArrayList<>()).add(record.getId());
    }

    // 注释：将同一期号的中奖记录通过已配置的推送渠道发送通知
    // 时间：2026/12/30 23:50
    private void notifyIssueWins(LotteryType type, String issue, List<PushWinRecordDto> wins, List<Long> recordIds) {
        LocalDateTime now = LocalDateTime.now();
        List<String> channels = pushConfigService.getConfiguredChannels();
        if (channels.isEmpty()) {
            for (Long recordId : recordIds) {
                updateWinNotify(recordId, WIN_NOTIFY_NONE, "未配置可用的推送渠道 (钉钉/飞书 Webhook)", now);
            }
            log.info("预测中奖但未配置推送渠道: type={}, issue={}, winCount={}", type.getCode(), issue, wins.size());
            return;
        }
        String title = pushMessageBuilder.buildWinTitle(type.getDisplayName(), issue);
        List<PushChannelResultDto> channelResults = new ArrayList<>();
        for (String channel : channels) {
            String markdown = pushMessageBuilder.buildWinMarkdown(wins, channel);
            channelResults.add(sendToChannel(channel, title, markdown));
        }
        boolean anySuccess = channelResults.stream().anyMatch(item -> Boolean.TRUE.equals(item.getSuccess()));
        String summary = buildNotifySummary(channelResults);
        int notifyStatus = anySuccess ? WIN_NOTIFY_SUCCESS : WIN_NOTIFY_PENDING;
        for (Long recordId : recordIds) {
            updateWinNotify(recordId, notifyStatus, summary, now);
        }
        log.info("预测中奖通知发送完成: type={}, issue={}, winCount={}, success={}, summary={}",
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

    private void updateRecord(Long id, PrizeJudgeResult judge, LocalDateTime now,
                              int winNotified, String notifyResult) {
        PredictionRecord update = new PredictionRecord();
        update.setId(id);
        update.setWinChecked(1);
        update.setWon(judge.isWon() ? 1 : 0);
        update.setPrizeLevel(judge.isWon() ? judge.getPrizeLevel() : null);
        update.setWinNotified(winNotified);
        update.setWinNotifyResult(truncate(notifyResult));
        update.setWinCheckedTime(now);
        predictionRecordMapper.updateById(update);
    }

    private void updateWinNotify(Long id, int winNotified, String notifyResult, LocalDateTime now) {
        PredictionRecord update = new PredictionRecord();
        update.setId(id);
        update.setWinChecked(1);
        update.setWon(1);
        update.setWinNotified(winNotified);
        update.setWinNotifyResult(truncate(notifyResult));
        update.setWinCheckedTime(now);
        predictionRecordMapper.updateById(update);
    }

    private String truncate(String value) {
        if (value == null || value.length() <= MAX_RESULT_LENGTH) {
            return value;
        }
        return value.substring(0, MAX_RESULT_LENGTH);
    }
}
