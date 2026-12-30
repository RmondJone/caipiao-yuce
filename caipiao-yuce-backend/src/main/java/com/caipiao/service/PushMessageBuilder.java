package com.caipiao.service;

import com.caipiao.domain.dto.prediction.NumberCombinationDto;
import com.caipiao.domain.dto.prediction.PredictionCandidateDto;
import com.caipiao.domain.dto.push.PushLotteryResultDto;
import com.caipiao.lottery.LotteryType;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Component
public class PushMessageBuilder {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final String DISCLAIMER = "⚠️ 彩票开奖属于独立随机事件，以上预测仅基于历史统计与模型分析，仅供研究与娱乐参考，不构成任何投注建议，请理性购彩。";
    private static final int MAX_REASONING_LENGTH = 300;
    private static final int MAX_LOCAL_CANDIDATES = 3;

    public String buildDailyTitle(String ruleName, LocalDateTime now) {
        String title = ruleName == null || ruleName.isBlank() ? "每日号码推荐" : ruleName;
        return "彩预测 · " + title + "（" + now.format(DATE_FORMATTER) + "）";
    }

    public String buildDailyMarkdown(List<PushLotteryResultDto> results, LocalDateTime now) {
        StringBuilder builder = new StringBuilder();
        builder.append("**🎯 彩预测 · 今日推荐号码**\n\n");
        builder.append("日期：").append(now.format(DATE_FORMATTER)).append("\n\n");
        for (PushLotteryResultDto item : results) {
            appendOverview(builder, item);
        }
        builder.append("---\n\n");
        builder.append("**📊 分析详情（仅供参考）**\n\n");
        for (PushLotteryResultDto item : results) {
            appendDetails(builder, item);
        }
        builder.append("---\n\n");
        builder.append(DISCLAIMER);
        return builder.toString();
    }

    public String buildTestTitle() {
        return "彩预测 · 推送测试";
    }

    public String buildTestMarkdown(String channelDisplayName, LocalDateTime now) {
        return "**✅ " + channelDisplayName + "推送测试成功**\n\n"
                + "推送时间：" + now.format(TIME_FORMATTER) + "\n\n"
                + "如果您看到这条消息，说明彩预测系统的" + channelDisplayName + "推送配置已生效。";
    }

    // 注释：渲染置顶的重点推荐号码
    // 时间：2026/12/30 23:30
    private void appendOverview(StringBuilder builder, PushLotteryResultDto item) {
        String typeName = item.getLotteryTypeName() == null ? item.getLotteryType() : item.getLotteryTypeName();
        String issue = item.getTargetIssue() == null || item.getTargetIssue().isBlank() ? "下期" : item.getTargetIssue();
        builder.append("**🔴 ").append(typeName).append(" · 第 ").append(issue).append(" 期**\n\n");
        if (!Boolean.TRUE.equals(item.getSuccess())) {
            builder.append("**预测生成失败**：").append(safeText(item.getErrorMessage(), "未知原因")).append("\n\n");
            return;
        }
        LotteryType type = resolveType(item.getLotteryType());
        String frontLabel = type != null ? type.getFrontLabel() : "前区";
        String backLabel = type != null ? type.getBackLabel() : "后区";
        builder.append("**🎯 推荐号码**\n\n");
        builder.append("**").append(frontLabel).append("：")
                .append(formatNumbers(item.getFrontNumbers()))
                .append("  ｜  ")
                .append(backLabel).append("：")
                .append(formatNumbers(item.getBackNumbers()))
                .append("**\n\n");
        if (Boolean.TRUE.equals(item.getLlmUsed()) && item.getLlmConfidence() != null) {
            builder.append("大模型置信度：").append(item.getLlmConfidence()).append("%\n\n");
        }
    }

    // 注释：渲染靠后显示的详细分析内容
    // 时间：2026/12/30 23:30
    private void appendDetails(StringBuilder builder, PushLotteryResultDto item) {
        if (!Boolean.TRUE.equals(item.getSuccess())) {
            return;
        }
        String typeName = item.getLotteryTypeName() == null ? item.getLotteryType() : item.getLotteryTypeName();
        String issue = item.getTargetIssue() == null || item.getTargetIssue().isBlank() ? "下期" : item.getTargetIssue();
        builder.append("**").append(typeName).append(" · 第 ").append(issue).append(" 期**\n\n");
        LotteryType type = resolveType(item.getLotteryType());
        String frontLabel = type != null ? type.getFrontLabel() : "前区";
        String backLabel = type != null ? type.getBackLabel() : "后区";
        if (item.getLocalEngineDesc() != null && !item.getLocalEngineDesc().isBlank()) {
            builder.append("本地引擎：").append(item.getLocalEngineDesc()).append("\n\n");
        }
        if (Boolean.TRUE.equals(item.getLlmUsed())) {
            String provider = safeText(item.getLlmProvider(), "");
            String model = safeText(item.getLlmModel(), "");
            String confidence = item.getLlmConfidence() == null ? "--" : String.valueOf(item.getLlmConfidence());
            builder.append("大模型融合：").append(provider).append(" / ").append(model)
                    .append("（置信度 ").append(confidence).append("%）\n\n");
            if (item.getLlmReasoning() != null && !item.getLlmReasoning().isBlank()) {
                builder.append("分析理由：").append(truncate(item.getLlmReasoning().trim(), MAX_REASONING_LENGTH)).append("\n\n");
            }
            if (item.getAlternatives() != null && !item.getAlternatives().isEmpty()) {
                builder.append("备选组合：").append(formatAlternatives(item.getAlternatives(), frontLabel, backLabel)).append("\n\n");
            }
        } else if (item.getLlmError() != null && !item.getLlmError().isBlank()) {
            builder.append("大模型说明：").append(item.getLlmError()).append("\n\n");
        }
        if (item.getLocalCandidates() != null && !item.getLocalCandidates().isEmpty()) {
            builder.append("本地候选：").append(formatLocalCandidates(item.getLocalCandidates(), frontLabel, backLabel)).append("\n\n");
        }
    }

    private String formatAlternatives(List<NumberCombinationDto> alternatives, String frontLabel, String backLabel) {
        StringBuilder builder = new StringBuilder();
        int limit = Math.min(alternatives.size(), 3);
        for (int i = 0; i < limit; i++) {
            NumberCombinationDto alt = alternatives.get(i);
            if (i > 0) {
                builder.append("；");
            }
            builder.append(frontLabel).append(" ").append(formatNumbers(alt.getFrontNumbers()))
                    .append(" + ").append(backLabel).append(" ").append(formatNumbers(alt.getBackNumbers()));
        }
        return builder.toString();
    }

    private String formatLocalCandidates(List<PredictionCandidateDto> candidates, String frontLabel, String backLabel) {
        StringBuilder builder = new StringBuilder();
        int limit = Math.min(candidates.size(), MAX_LOCAL_CANDIDATES);
        for (int i = 0; i < limit; i++) {
            PredictionCandidateDto candidate = candidates.get(i);
            if (i > 0) {
                builder.append("；");
            }
            String strategyName = candidate.getStrategyName() == null ? "候选" + (i + 1) : candidate.getStrategyName();
            builder.append(i + 1).append(".").append(strategyName).append(" ")
                    .append(frontLabel).append(" ").append(formatNumbers(candidate.getFrontNumbers()))
                    .append(" + ").append(backLabel).append(" ").append(formatNumbers(candidate.getBackNumbers()));
            if (candidate.getScore() != null) {
                builder.append("（评分 ").append(candidate.getScore()).append("）");
            }
        }
        return builder.toString();
    }

    private String formatNumbers(List<Integer> numbers) {
        if (numbers == null || numbers.isEmpty()) {
            return "--";
        }
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < numbers.size(); i++) {
            if (i > 0) {
                builder.append(" ");
            }
            Integer num = numbers.get(i);
            if (num == null) {
                builder.append("--");
            } else {
                builder.append(String.format("%02d", num));
            }
        }
        return builder.toString();
    }

    private LotteryType resolveType(String code) {
        if (code == null || code.isBlank()) {
            return null;
        }
        try {
            return LotteryType.fromCode(code);
        } catch (Exception e) {
            return null;
        }
    }

    private String safeText(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private String truncate(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) {
            return value == null ? "" : value;
        }
        return value.substring(0, maxLength) + "...";
    }
}
