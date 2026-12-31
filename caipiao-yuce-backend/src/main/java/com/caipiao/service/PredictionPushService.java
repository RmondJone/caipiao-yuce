package com.caipiao.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.caipiao.common.exception.BusinessException;
import com.caipiao.common.response.ResultCode;
import com.caipiao.domain.dto.prediction.NumberCombinationDto;
import com.caipiao.domain.dto.prediction.PredictGenerateParamDto;
import com.caipiao.domain.dto.prediction.PredictGenerateResponseDto;
import com.caipiao.domain.dto.prediction.PredictionCandidateDto;
import com.caipiao.domain.dto.push.PushChannelResultDto;
import com.caipiao.domain.dto.push.PushExecuteResultDto;
import com.caipiao.domain.dto.push.PushLotteryResultDto;
import com.caipiao.domain.dto.push.PushTestResultDto;
import com.caipiao.domain.entity.PushRule;
import com.caipiao.domain.entity.SysUser;
import com.caipiao.domain.entity.UserNumber;
import com.caipiao.lottery.LotteryRuleService;
import com.caipiao.lottery.LotteryType;
import com.caipiao.mapper.SysUserMapper;
import com.caipiao.mapper.UserNumberMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class PredictionPushService {

    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final int RECOMMENDED_LIMIT = 5;
    private static final int LLM_ALTERNATIVE_LIMIT = 2;

    private final PushConfigService pushConfigService;
    private final PushRuleService pushRuleService;
    private final PredictionService predictionService;
    private final PushSenderService pushSenderService;
    private final PushMessageBuilder pushMessageBuilder;
    private final SysUserMapper sysUserMapper;
    private final UserNumberMapper userNumberMapper;
    private final LotteryRuleService lotteryRuleService;

    public PushExecuteResultDto runRule(Long ruleId) {
        PushRule rule = pushRuleService.getRule(ruleId);
        LocalDateTime now = LocalDateTime.now();
        String executedAt = now.format(DATE_TIME_FORMATTER);

        List<LotteryType> types = pushRuleService.parseLotteryTypes(rule.getLotteryTypes());
        if (types.isEmpty()) {
            return buildFailResult(rule.getId(), executedAt, "规则未配置有效的预测彩种");
        }

        Long userId = resolveOperatorUserId();
        if (userId == null) {
            return buildFailResult(rule.getId(), executedAt, "尚未初始化管理员账号，无法生成预测");
        }

        List<PushLotteryResultDto> lotteryResults = new ArrayList<>();
        for (LotteryType type : types) {
            lotteryResults.add(generateForType(userId, rule, type));
        }

        boolean anyPredictionSuccess = lotteryResults.stream().anyMatch(item -> Boolean.TRUE.equals(item.getSuccess()));
        if (!anyPredictionSuccess) {
            String summary = "全部彩种预测生成失败：" + collectFailureMessages(lotteryResults);
            pushRuleService.recordPushResult(rule.getId(), now, summary);
            return PushExecuteResultDto.builder()
                    .success(false)
                    .message(summary)
                    .executedAt(executedAt)
                    .lotteryResults(lotteryResults)
                    .channelResults(new ArrayList<>())
                    .build();
        }

        List<String> ruleChannels = pushRuleService.parseChannels(rule.getChannels());
        List<String> readyChannels = new ArrayList<>();
        List<PushChannelResultDto> channelResults = new ArrayList<>();
        for (String channel : ruleChannels) {
            if (pushConfigService.isChannelConfigured(channel)) {
                readyChannels.add(channel);
            } else {
                channelResults.add(PushChannelResultDto.builder()
                        .channel(channel)
                        .displayName(pushConfigService.getChannelDisplayName(channel))
                        .success(false)
                        .message("未配置" + pushConfigService.getChannelDisplayName(channel) + " Webhook 地址")
                        .build());
            }
        }
        if (readyChannels.isEmpty()) {
            String summary = "预测已生成，但规则所选渠道均未配置 Webhook 地址";
            pushRuleService.recordPushResult(rule.getId(), now, summary);
            return PushExecuteResultDto.builder()
                    .success(false)
                    .message(summary)
                    .executedAt(executedAt)
                    .lotteryResults(lotteryResults)
                    .channelResults(channelResults)
                    .build();
        }

        String title = pushMessageBuilder.buildDailyTitle(rule.getName(), now);
        for (String channel : readyChannels) {
            String markdown = pushMessageBuilder.buildDailyMarkdown(lotteryResults, now, channel);
            channelResults.add(sendToChannel(channel, title, markdown));
        }

        boolean allChannelsSuccess = channelResults.stream().allMatch(item -> Boolean.TRUE.equals(item.getSuccess()));
        boolean anyChannelSuccess = channelResults.stream().anyMatch(item -> Boolean.TRUE.equals(item.getSuccess()));
        String summary = buildSummary(channelResults);
        pushRuleService.recordPushResult(rule.getId(), now, summary);
        log.info("预测推送执行完成: ruleId={}, ruleName={}, success={}, summary={}",
                rule.getId(), rule.getName(), anyChannelSuccess, summary);

        return PushExecuteResultDto.builder()
                .success(anyChannelSuccess && allChannelsSuccess)
                .message(summary)
                .executedAt(executedAt)
                .lotteryResults(lotteryResults)
                .channelResults(channelResults)
                .build();
    }

    public PushTestResultDto sendTest(String channelCode, String inputWebhook, String inputSecret) {
        String channel = channelCode == null ? "" : channelCode.trim().toUpperCase();
        if (!PushConfigService.CHANNEL_DINGTALK.equals(channel) && !PushConfigService.CHANNEL_FEISHU.equals(channel)) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "不支持的推送渠道，仅支持 DINGTALK / FEISHU");
        }
        String displayName = pushConfigService.getChannelDisplayName(channel);
        String webhook = inputWebhook != null && !inputWebhook.isBlank()
                ? inputWebhook.trim() : pushConfigService.getChannelWebhook(channel);
        if (webhook == null || webhook.isBlank()) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(),
                    "尚未配置" + displayName + " Webhook 地址，请填写后再测试");
        }
        String secret = inputSecret != null && !inputSecret.isBlank()
                ? inputSecret.trim() : pushConfigService.getChannelSecret(channel);
        LocalDateTime now = LocalDateTime.now();
        String title = pushMessageBuilder.buildTestTitle();
        String markdown = pushMessageBuilder.buildTestMarkdown(displayName, now);
        PushChannelResultDto result = sendToChannel(webhook, secret, channel, title, markdown);
        return PushTestResultDto.builder()
                .success(result.getSuccess())
                .channel(channel)
                .displayName(displayName)
                .message(result.getMessage())
                .build();
    }

    private PushLotteryResultDto generateForType(Long userId, PushRule rule, LotteryType type) {
        try {
            PredictGenerateParamDto param = new PredictGenerateParamDto();
            param.setLotteryType(type.getCode());
            param.setIncludeLlm(rule.getIncludeLlm() == null || rule.getIncludeLlm() == 1);
            int candidateCount = rule.getCandidateCount() == null ? 5 : rule.getCandidateCount();
            param.setCandidateCount(Math.max(1, Math.min(candidateCount, 10)));
            int llmHistoryCount = rule.getLlmHistoryCount() == null ? 200 : rule.getLlmHistoryCount();
            param.setLlmHistoryCount(Math.max(1, Math.min(llmHistoryCount, 5000)));
            PredictGenerateResponseDto response = predictionService.generate(userId, param);
            return toLotteryResult(userId, type, response);
        } catch (Exception e) {
            log.warn("定时预测生成失败: ruleId={}, type={}, error={}", rule.getId(), type.getCode(), e.getMessage());
            return PushLotteryResultDto.builder()
                    .lotteryType(type.getCode())
                    .lotteryTypeName(type.getDisplayName())
                    .success(false)
                    .errorMessage(e.getMessage())
                    .build();
        }
    }

    private PushLotteryResultDto toLotteryResult(Long userId, LotteryType type, PredictGenerateResponseDto response) {
        PushLotteryResultDto.PushLotteryResultDtoBuilder builder = PushLotteryResultDto.builder()
                .lotteryType(response.getLotteryType())
                .lotteryTypeName(response.getLotteryTypeName())
                .targetIssue(response.getTargetIssue())
                .frontNumbers(response.getRecommendedFrontNumbers())
                .backNumbers(response.getRecommendedBackNumbers())
                .localEngineDesc(response.getLocalEngineDesc())
                .llmUsed(response.getLlmUsed())
                .llmProvider(response.getLlmProvider())
                .llmModel(response.getLlmModel())
                .llmError(response.getLlmError())
                .localCandidates(response.getLocalCandidates())
                .success(true);
        if (response.getLlmResult() != null) {
            builder.llmConfidence(response.getLlmResult().getConfidence())
                    .llmReasoning(response.getLlmResult().getReasoning())
                    .alternatives(response.getLlmResult().getAlternatives());
        }
        List<NumberCombinationDto> userNumbers = loadUserNumbers(userId, type, response.getTargetIssue());
        builder.recommendedNumbers(buildRecommendedNumbers(response, userNumbers));
        return builder.build();
    }

    // 注释：加载当前用户号码簿中该彩种的号码（指定了其他期号的记录跳过）
    // 时间：2026/12/31 10:30
    private List<NumberCombinationDto> loadUserNumbers(Long userId, LotteryType type, String targetIssue) {
        List<NumberCombinationDto> result = new ArrayList<>();
        if (userId == null) {
            return result;
        }
        List<UserNumber> numbers = userNumberMapper.selectList(new LambdaQueryWrapper<UserNumber>()
                .eq(UserNumber::getUserId, userId)
                .eq(UserNumber::getLotteryType, type.getCode())
                .orderByAsc(UserNumber::getId));
        if (numbers == null) {
            return result;
        }
        for (UserNumber number : numbers) {
            if (number.getIssue() != null && !number.getIssue().isBlank()
                    && targetIssue != null && !targetIssue.isBlank()
                    && !number.getIssue().trim().equals(targetIssue.trim())) {
                continue;
            }
            List<Integer> front = lotteryRuleService.fromCsv(number.getFrontNumbers());
            List<Integer> back = lotteryRuleService.fromCsv(number.getBackNumbers());
            if (front.size() < type.getFrontCount() || back.size() < type.getBackCount()) {
                continue;
            }
            result.add(NumberCombinationDto.builder()
                    .frontNumbers(front)
                    .backNumbers(back)
                    .build());
        }
        return result;
    }

    // 注释：合并推荐号码：大模型主推与备选 → 号码簿号码 → 本地候选补足至5注（去重）
    // 时间：2026/12/31 10:30
    private List<NumberCombinationDto> buildRecommendedNumbers(
            PredictGenerateResponseDto response,
            List<NumberCombinationDto> userNumbers
    ) {
        Map<String, NumberCombinationDto> merged = new LinkedHashMap<>();
        addCombination(merged, response.getRecommendedFrontNumbers(), response.getRecommendedBackNumbers());
        if (response.getLlmResult() != null && response.getLlmResult().getAlternatives() != null) {
            int altLimit = Math.min(response.getLlmResult().getAlternatives().size(), LLM_ALTERNATIVE_LIMIT);
            for (int i = 0; i < altLimit && merged.size() < RECOMMENDED_LIMIT; i++) {
                NumberCombinationDto alt = response.getLlmResult().getAlternatives().get(i);
                addCombination(merged, alt.getFrontNumbers(), alt.getBackNumbers());
            }
        }
        if (userNumbers != null) {
            for (NumberCombinationDto number : userNumbers) {
                if (merged.size() >= RECOMMENDED_LIMIT) {
                    break;
                }
                addCombination(merged, number.getFrontNumbers(), number.getBackNumbers());
            }
        }
        if (response.getLocalCandidates() != null) {
            for (PredictionCandidateDto candidate : response.getLocalCandidates()) {
                if (merged.size() >= RECOMMENDED_LIMIT) {
                    break;
                }
                addCombination(merged, candidate.getFrontNumbers(), candidate.getBackNumbers());
            }
        }
        return new ArrayList<>(merged.values());
    }

    // 注释：按号码组合去重后加入推荐集合
    // 时间：2026/12/31 10:30
    private void addCombination(Map<String, NumberCombinationDto> merged, List<Integer> front, List<Integer> back) {
        if (front == null || front.isEmpty() || back == null || back.isEmpty()) {
            return;
        }
        String key = combinationKey(front, back);
        if (merged.containsKey(key)) {
            return;
        }
        merged.put(key, NumberCombinationDto.builder()
                .frontNumbers(new ArrayList<>(front))
                .backNumbers(new ArrayList<>(back))
                .build());
    }

    private String combinationKey(List<Integer> front, List<Integer> back) {
        return sortedKey(front) + "|" + sortedKey(back);
    }

    private String sortedKey(List<Integer> numbers) {
        return numbers.stream()
                .filter(Objects::nonNull)
                .sorted()
                .map(String::valueOf)
                .collect(Collectors.joining(","));
    }

    private PushChannelResultDto sendToChannel(String channel, String title, String markdown) {
        String webhook = pushConfigService.getChannelWebhook(channel);
        String secret = pushConfigService.getChannelSecret(channel);
        return sendToChannel(webhook, secret, channel, title, markdown);
    }

    private PushChannelResultDto sendToChannel(String webhook, String secret, String channel, String title, String markdown) {
        if (PushConfigService.CHANNEL_DINGTALK.equals(channel)) {
            return pushSenderService.sendDingTalk(webhook, secret, title, markdown);
        }
        return pushSenderService.sendFeishu(webhook, secret, title, markdown);
    }

    private Long resolveOperatorUserId() {
        SysUser user = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .orderByAsc(SysUser::getId)
                .last("LIMIT 1"));
        return user == null ? null : user.getId();
    }

    private String collectFailureMessages(List<PushLotteryResultDto> items) {
        StringBuilder builder = new StringBuilder();
        for (PushLotteryResultDto item : items) {
            if (builder.length() > 0) {
                builder.append("；");
            }
            builder.append(item.getLotteryTypeName())
                    .append(": ")
                    .append(item.getErrorMessage() == null ? "未知原因" : item.getErrorMessage());
        }
        return builder.toString();
    }

    private String buildSummary(List<PushChannelResultDto> channelResults) {
        StringBuilder builder = new StringBuilder("预测推送完成：");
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

    private PushExecuteResultDto buildFailResult(Long ruleId, String executedAt, String message) {
        pushRuleService.recordPushResult(ruleId, LocalDateTime.now(), message);
        return PushExecuteResultDto.builder()
                .success(false)
                .message(message)
                .executedAt(executedAt)
                .lotteryResults(new ArrayList<>())
                .channelResults(new ArrayList<>())
                .build();
    }
}
