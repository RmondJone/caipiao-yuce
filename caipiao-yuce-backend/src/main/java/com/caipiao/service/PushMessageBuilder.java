package com.caipiao.service;

import com.caipiao.domain.dto.prediction.NumberCombinationDto;
import com.caipiao.domain.dto.prediction.PredictionCandidateDto;
import com.caipiao.domain.dto.push.PushLotteryResultDto;
import com.caipiao.domain.dto.push.PushWinNumberDto;
import com.caipiao.domain.dto.push.PushWinRecordDto;
import com.caipiao.lottery.LotteryType;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

@Component
public class PushMessageBuilder {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final String DISCLAIMER = "⚠️ 彩票开奖属于独立随机事件，以上预测仅基于历史统计与模型分析，仅供研究与娱乐参考，不构成任何投注建议，请理性购彩。";
    private static final int MAX_REASONING_LENGTH = 300;
    private static final String CHANNEL_FEISHU = "FEISHU";

    public String buildDailyTitle(String ruleName, LocalDateTime now) {
        String title = ruleName == null || ruleName.isBlank() ? "每日号码推荐" : ruleName;
        return "彩预测 · " + title + "（" + now.format(DATE_FORMATTER) + "）";
    }

    public String buildDailyMarkdown(List<PushLotteryResultDto> results, LocalDateTime now) {
        return buildDailyMarkdown(results, now, "DINGTALK");
    }

    public String buildDailyMarkdown(List<PushLotteryResultDto> results, LocalDateTime now, String channel) {
        StringBuilder builder = new StringBuilder();
        builder.append("**🎯 彩预测 · 今日推荐号码**\n\n");
        builder.append("日期：").append(now.format(DATE_FORMATTER)).append("\n\n");
        for (PushLotteryResultDto item : results) {
            appendLotterySection(builder, item, channel);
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

    // 注释：构建预测中奖通知标题
    // 时间：2026/12/30 23:45
    public String buildWinTitle(String lotteryTypeName, String issue) {
        return "彩预测 · 中奖通知（" + lotteryTypeName + " 第 " + issue + " 期）";
    }

    // 注释：构建预测中奖通知 Markdown 内容
    // 时间：2026/12/30 23:45
    public String buildWinMarkdown(List<PushWinRecordDto> records, String channel) {
        StringBuilder builder = new StringBuilder();
        builder.append("**🎉 恭喜！您关注的预测中奖啦**\n\n");
        String currentKey = null;
        for (PushWinRecordDto item : records) {
            String issue = safeText(item.getIssue(), "未知期号");
            String typeName = safeText(item.getLotteryTypeName(),
                    safeText(item.getLotteryType(), "未知彩种"));
            String groupKey = item.getLotteryType() + ":" + issue;
            if (!groupKey.equals(currentKey)) {
                currentKey = groupKey;
                appendWinGroupHeader(builder, item, typeName, issue, channel);
            }
            appendWinRecordLine(builder, item, channel);
        }
        builder.append("---\n\n");
        builder.append(DISCLAIMER);
        return builder.toString();
    }

    // 注释：渲染中奖通知中的彩种与开奖号码分组头
    // 时间：2026/12/30 23:45
    private void appendWinGroupHeader(
            StringBuilder builder,
            PushWinRecordDto item,
            String typeName,
            String issue,
            String channel
    ) {
        builder.append("**🔴 ").append(typeName).append(" · 第 ").append(issue).append(" 期**\n\n");
        if (item.getDrawDate() != null && !item.getDrawDate().isBlank()) {
            builder.append("开奖日期：").append(item.getDrawDate()).append("\n\n");
        }
        LotteryType type = resolveType(item.getLotteryType());
        String frontLabel = type != null ? type.getFrontLabel() : "前区";
        String backLabel = type != null ? type.getBackLabel() : "后区";
        builder.append("**本期开奖号码**\n");
        appendNumberLine(builder, frontLabel, backLabel,
                item.getDrawFrontNumbers(), item.getDrawBackNumbers(), channel);
    }

    // 注释：渲染单条中奖预测记录
    // 时间：2026/12/30 23:45
    private void appendWinRecordLine(StringBuilder builder, PushWinRecordDto item, String channel) {
        LotteryType type = resolveType(item.getLotteryType());
        String frontLabel = type != null ? type.getFrontLabel() : "前区";
        String backLabel = type != null ? type.getBackLabel() : "后区";
        builder.append("**预测中奖 · ").append(safeText(item.getPrizeLevel(), "中奖"))
                .append("**\n");
        builder.append("推荐号码：")
                .append(formatColoredNumbers(item.getFrontNumbers(), false, channel))
                .append("  ｜  ")
                .append(formatColoredNumbers(item.getBackNumbers(), true, channel))
                .append("\n\n");
        builder.append("命中：").append(frontLabel).append(" ")
                .append(item.getMatchedFrontCount() == null ? 0 : item.getMatchedFrontCount())
                .append(" 个、").append(backLabel).append(" ")
                .append(item.getMatchedBackCount() == null ? 0 : item.getMatchedBackCount())
                .append(" 个");
        if (item.getPrizeRule() != null && !item.getPrizeRule().isBlank()) {
            builder.append("（").append(item.getPrizeRule()).append("）");
        }
        builder.append("\n\n");
    }

    // 注释：构建号码簿中奖通知标题
    // 时间：2026/12/31 00:30
    public String buildNumberWinTitle(String lotteryTypeName, String issue) {
        return "彩预测 · 号码簿中奖通知（" + lotteryTypeName + " 第 " + issue + " 期）";
    }

    // 注释：构建号码簿中奖通知 Markdown 内容
    // 时间：2026/12/31 00:30
    public String buildNumberWinMarkdown(List<PushWinNumberDto> records, String channel) {
        StringBuilder builder = new StringBuilder();
        builder.append("**🎉 恭喜！您的号码簿号码中奖啦**\n\n");
        String currentKey = null;
        for (PushWinNumberDto item : records) {
            String issue = safeText(item.getIssue(), "未知期号");
            String typeName = safeText(item.getLotteryTypeName(),
                    safeText(item.getLotteryType(), "未知彩种"));
            String groupKey = item.getLotteryType() + ":" + issue;
            if (!groupKey.equals(currentKey)) {
                currentKey = groupKey;
                builder.append("**🔴 ").append(typeName).append(" · 第 ").append(issue).append(" 期**\n\n");
                if (item.getDrawDate() != null && !item.getDrawDate().isBlank()) {
                    builder.append("开奖日期：").append(item.getDrawDate()).append("\n\n");
                }
                LotteryType type = resolveType(item.getLotteryType());
                String frontLabel = type != null ? type.getFrontLabel() : "前区";
                String backLabel = type != null ? type.getBackLabel() : "后区";
                builder.append("**本期开奖号码**\n");
                appendNumberLine(builder, frontLabel, backLabel,
                        item.getDrawFrontNumbers(), item.getDrawBackNumbers(), channel);
            }
            appendWinNumberLine(builder, item, channel);
        }
        builder.append("---\n\n");
        builder.append(DISCLAIMER);
        return builder.toString();
    }

    // 注释：渲染单条号码簿中奖记录
    // 时间：2026/12/31 00:30
    private void appendWinNumberLine(StringBuilder builder, PushWinNumberDto item, String channel) {
        LotteryType type = resolveType(item.getLotteryType());
        String frontLabel = type != null ? type.getFrontLabel() : "前区";
        String backLabel = type != null ? type.getBackLabel() : "后区";
        builder.append("**号码簿中奖 · ").append(safeText(item.getPrizeLevel(), "中奖"))
                .append("**");
        if (item.getNote() != null && !item.getNote().isBlank()) {
            builder.append("（").append(item.getNote()).append("）");
        }
        builder.append("\n");
        builder.append("号码：")
                .append(formatColoredNumbers(item.getFrontNumbers(), false, channel))
                .append("  ｜  ")
                .append(formatColoredNumbers(item.getBackNumbers(), true, channel))
                .append("\n\n");
        builder.append("命中：").append(frontLabel).append(" ")
                .append(item.getMatchedFrontCount() == null ? 0 : item.getMatchedFrontCount())
                .append(" 个、").append(backLabel).append(" ")
                .append(item.getMatchedBackCount() == null ? 0 : item.getMatchedBackCount())
                .append(" 个");
        if (item.getPrizeRule() != null && !item.getPrizeRule().isBlank()) {
            builder.append("（").append(item.getPrizeRule()).append("）");
        }
        builder.append("\n\n");
    }

    public String buildTestTitle() {
        return "彩预测 · 推送测试";
    }

    public String buildTestMarkdown(String channelDisplayName, LocalDateTime now) {
        return "**✅ " + channelDisplayName + "推送测试成功**\n\n"
                + "推送时间：" + now.format(TIME_FORMATTER) + "\n\n"
                + "如果您看到这条消息，说明彩预测系统的" + channelDisplayName + "推送配置已生效。";
    }

    // 注释：渲染每个彩种的大模型推荐号码与本地代码计算候选
    // 时间：2026/12/30 19:10
    private void appendLotterySection(StringBuilder builder, PushLotteryResultDto item, String channel) {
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

        builder.append("**🤖 大模型推荐号码**\n\n");
        if (Boolean.TRUE.equals(item.getLlmUsed())) {
            builder.append("**主推**\n");
            appendNumberLine(builder, frontLabel, backLabel, item.getFrontNumbers(), item.getBackNumbers(), channel);
            List<NumberCombinationDto> alternatives = item.getAlternatives();
            if (alternatives != null && !alternatives.isEmpty()) {
                int altLimit = Math.min(alternatives.size(), 2);
                for (int i = 0; i < altLimit; i++) {
                    NumberCombinationDto alt = alternatives.get(i);
                    builder.append("**备选 ").append(i + 1).append("**\n");
                    appendNumberLine(builder, frontLabel, backLabel, alt.getFrontNumbers(), alt.getBackNumbers(), channel);
                }
            }
            if (item.getLlmConfidence() != null) {
                builder.append("模型主观置信度：").append(item.getLlmConfidence()).append("%（非中奖概率）\n\n");
            }
        } else {
            builder.append("本次未使用大模型（未开启或调用失败），结果由本地代码计算生成\n\n");
        }

        if (item.getLocalCandidates() != null && !item.getLocalCandidates().isEmpty()) {
            builder.append("**🧮 本地代码计算候选 (").append(item.getLocalCandidates().size()).append(" 注)**\n\n");
            for (int i = 0; i < item.getLocalCandidates().size(); i++) {
                PredictionCandidateDto candidate = item.getLocalCandidates().get(i);
                String strategyName = candidate.getStrategyName() == null ? "候选" + (i + 1) : candidate.getStrategyName();
                builder.append("**").append(i + 1).append(". ").append(strategyName).append("** ");
                if (candidate.getScore() != null) {
                    builder.append("（评分 ").append(candidate.getScore()).append("）");
                }
                builder.append("\n");
                appendNumberLine(builder, frontLabel, backLabel,
                        candidate.getFrontNumbers(), candidate.getBackNumbers(), channel);
            }
        }
    }

    // 注释：渲染带红蓝颜色的号码行
    // 时间：2026/12/30 19:10
    private void appendNumberLine(
            StringBuilder builder,
            String frontLabel,
            String backLabel,
            List<Integer> frontNumbers,
            List<Integer> backNumbers,
            String channel
    ) {
        builder.append("🔴 **").append(frontLabel).append("**：")
                .append(formatColoredNumbers(frontNumbers, false, channel))
                .append("  ｜  🔵 **").append(backLabel).append("**：")
                .append(formatColoredNumbers(backNumbers, true, channel))
                .append("\n\n");
    }

    // 注释：按推送渠道使用对应的字体颜色标签格式化号码
    // 时间：2026/12/30 19:10
    private String formatColoredNumbers(List<Integer> numbers, boolean backArea, String channel) {
        if (numbers == null || numbers.isEmpty()) {
            return "--";
        }
        return numbers.stream()
                .map(num -> formatColoredNumber(num, backArea, channel))
                .collect(Collectors.joining(" "));
    }

    private String formatColoredNumber(Integer num, boolean backArea, String channel) {
        if (num == null) {
            return "--";
        }
        String text = String.format("%02d", num);
        if (CHANNEL_FEISHU.equalsIgnoreCase(channel)) {
            return "<font color='" + (backArea ? "blue" : "red") + "'>" + text + "</font>";
        }
        return "<font color=" + (backArea ? "#1E88E5" : "#E53935") + ">" + text + "</font>";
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
        if (item.getLocalEngineDesc() != null && !item.getLocalEngineDesc().isBlank()) {
            builder.append("本地引擎：").append(item.getLocalEngineDesc()).append("\n\n");
        }
        if (Boolean.TRUE.equals(item.getLlmUsed())) {
            String provider = safeText(item.getLlmProvider(), "");
            String model = safeText(item.getLlmModel(), "");
            String confidence = item.getLlmConfidence() == null ? "--" : String.valueOf(item.getLlmConfidence());
            builder.append("大模型融合：").append(provider).append(" / ").append(model)
                    .append("（主观置信度 ").append(confidence).append("%）\n\n");
            if (item.getLlmReasoning() != null && !item.getLlmReasoning().isBlank()) {
                builder.append("分析理由：").append(truncate(item.getLlmReasoning().trim(), MAX_REASONING_LENGTH)).append("\n\n");
            }
        } else if (item.getLlmError() != null && !item.getLlmError().isBlank()) {
            builder.append("大模型说明：").append(item.getLlmError()).append("\n\n");
        }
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
