package com.caipiao.brain.prediction;

import com.caipiao.domain.dto.prediction.NumberStatDto;
import com.caipiao.domain.dto.prediction.PredictionCandidateDto;
import com.caipiao.domain.entity.LotteryDraw;
import com.caipiao.lottery.LotteryType;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Component
public class LlmPromptBuilder {

    public static final int RECOMMENDED_HISTORY_COUNT = 200;

    public String buildSystemPrompt() {
        return "你是一名严谨的统计学家与数据分析助手，只基于给定历史数据做娱乐性的统计解读。"
                + "你清楚彩票每期开奖近似独立同分布，历史统计不能改变单注中奖概率，也不能预测未来结果；"
                + "你应当尊重样本量与随机波动，区分统计上的正常波动与真实趋势，不夸大预测能力，不作出必中、稳赢等承诺。"
                + "你必须只输出一个合法 JSON 对象，不要输出 Markdown 代码块、解释文字、思考过程或额外符号。"
                + "JSON 必须一次性完整输出，字符串中的双引号必须转义，禁止在 JSON 前后添加任何说明。";
    }

    public String buildUserPrompt(
            LotteryType type,
            String targetIssue,
            List<LotteryDraw> allDesc,
            LocalPredictionResult local,
            String customPrompt,
            int historyCount
    ) {
        int totalCount = allDesc.size();
        int effectiveCount = Math.max(1, Math.min(historyCount, totalCount));
        List<LotteryDraw> recentDesc = allDesc.subList(0, effectiveCount);

        StringBuilder sb = new StringBuilder();
        sb.append("请为【").append(type.getDisplayName()).append("】第 ").append(targetIssue)
                .append(" 期提供娱乐性选号建议与统计解读。\n");
        sb.append("规则：").append(type.getDescription()).append("。\n");
        sb.append("号码格式：frontNumbers 为").append(type.getFrontLabel()).append(" ").append(type.getFrontCount())
                .append(" 个 1~").append(type.getFrontMax()).append(" 的互不相同号码；backNumbers 为")
                .append(type.getBackLabel()).append(" ").append(type.getBackCount()).append(" 个 1~")
                .append(type.getBackMax()).append(" 的互不相同号码。\n")
                .append("注意：frontNumbers 与 backNumbers 都必须是 JSON 数组，即使后区只有 1 个号码也必须写成数组，例如 \"backNumbers\":[14]。\n\n");

        sb.append("【统计口径与约束】\n");
        sb.append("- 每期开奖近似独立同分布，历史出现的冷热与遗漏不改变下一期单注中奖概率；\n");
        sb.append("- 本地统计引擎的冷热与遗漏指标基于全部 ").append(totalCount).append(" 期历史数据计算；\n");
        sb.append("- 下方原始开奖明细展示最近 ").append(effectiveCount).append(" 期，仅用于观察近期结构变化；\n");
        sb.append("- 你应在 reasoning 中明确这是基于历史统计的娱乐性参考，并说明样本随机性与不确定性。\n");
        if (effectiveCount > RECOMMENDED_HISTORY_COUNT) {
            sb.append("- 重要提示：本次提供的原始开奖明细为 ").append(effectiveCount).append(" 期，超过建议的 ")
                    .append(RECOMMENDED_HISTORY_COUNT).append(" 期；长上下文可能导致注意力分散，分析准确度与可信度下降，")
                    .append("请在 reasoning 中明确提示这一局限并保持更高不确定性。\n");
        }
        sb.append("\n");

        sb.append("【最近 ").append(effectiveCount).append(" 期开奖明细（由新到旧）】\n");
        for (LotteryDraw draw : recentDesc) {
            sb.append("第").append(draw.getIssue()).append("期: 前区[")
                    .append(draw.getFrontNumbers()).append("] 后区[")
                    .append(draw.getBackNumbers()).append("]\n");
        }

        sb.append("\n【全量 ").append(totalCount).append(" 期统计摘要】\n");
        sb.append("前区冷热统计：");
        sb.append(formatStats(local.getFrontStats(), type.getFrontLabel()));
        sb.append("\n后区冷热统计：");
        sb.append(formatStats(local.getBackStats(), type.getBackLabel()));
        sb.append("\n\n【最近 ").append(effectiveCount).append(" 期窗口统计】\n");
        sb.append(buildWindowStats(type, recentDesc));

        sb.append("\n【本地统计引擎候选】\n");
        for (PredictionCandidateDto candidate : local.getCandidates()) {
            sb.append("- [").append(candidate.getStrategyName()).append("] 前区")
                    .append(candidate.getFrontNumbers()).append(" 后区")
                    .append(candidate.getBackNumbers()).append(" 评分")
                    .append(candidate.getScore()).append("\n");
        }

        if (customPrompt != null && !customPrompt.isBlank()) {
            sb.append("\n【用户自定义预测要求（请在遵守号码规则与 JSON 输出格式的前提下优先满足）】\n");
            sb.append(customPrompt.trim()).append("\n");
        }

        sb.append("\n【任务要求】\n");
        sb.append("请综合冷热号、遗漏回补、奇偶与大小区间分布等因素，给出你的推荐号码、0~100 的置信度与不超过 200 字的中文分析理由。\n");
        sb.append("confidence 应反映你对该号码组合的统计把握程度：在公平随机开奖下不应给出过高置信度，样本波动越大、数据期数越异常时置信度应更保守。\n");
        sb.append("输出 JSON 格式严格如下：\n");
        sb.append("{\"frontNumbers\":[...],\"backNumbers\":[...],\"confidence\":0到100的整数,")
                .append("\"reasoning\":\"不超过200字的中文分析理由\",\"alternatives\":[{\"frontNumbers\":[...],\"backNumbers\":[...]}]}\n");
        sb.append("alternatives 最多 2 组，可选。请务必确保号码个数、范围、去重全部符合规则。");
        sb.append("只输出上述 JSON 对象本身，不要输出任何思考过程、Markdown 标记或额外文字。");
        return sb.toString();
    }

    private String formatStats(List<NumberStatDto> stats, String label) {
        if (stats == null || stats.isEmpty()) {
            return "无";
        }
        String hot = stats.stream()
                .sorted(Comparator.comparingInt(NumberStatDto::getFrequency).reversed())
                .limit(6)
                .map(s -> s.getNumber() + "(出现" + s.getFrequency() + "次)")
                .collect(Collectors.joining("、"));
        String cold = stats.stream()
                .sorted(Comparator.comparingInt(NumberStatDto::getOmission).reversed())
                .limit(6)
                .map(s -> s.getNumber() + "(遗漏" + s.getOmission() + "期)")
                .collect(Collectors.joining("、"));
        return label + "高频: " + hot + "；" + label + "高遗漏: " + cold;
    }

    // 注释：计算指定窗口内的冷热号与遗漏统计，作为大模型窗口分析输入
    // 时间：2026/12/30 18:45
    private String buildWindowStats(LotteryType type, List<LotteryDraw> draws) {
        if (draws == null || draws.isEmpty()) {
            return "无";
        }
        int frontMax = type.getFrontMax();
        int backMax = type.getBackMax();
        int[] frontFreq = new int[frontMax + 1];
        int[] backFreq = new int[backMax + 1];
        int[] frontOmission = new int[frontMax + 1];
        int[] backOmission = new int[backMax + 1];
        Arrays.fill(frontOmission, draws.size());
        Arrays.fill(backOmission, draws.size());

        for (int i = 0; i < draws.size(); i++) {
            LotteryDraw draw = draws.get(i);
            for (Integer num : parseCsv(draw.getFrontNumbers())) {
                if (num >= 1 && num <= frontMax) {
                    frontFreq[num]++;
                    if (frontOmission[num] == draws.size()) {
                        frontOmission[num] = i;
                    }
                }
            }
            for (Integer num : parseCsv(draw.getBackNumbers())) {
                if (num >= 1 && num <= backMax) {
                    backFreq[num]++;
                    if (backOmission[num] == draws.size()) {
                        backOmission[num] = i;
                    }
                }
            }
        }

        String frontLabel = type.getFrontLabel();
        String backLabel = type.getBackLabel();
        return frontLabel + " 高频: " + formatRanked(frontFreq, frontMax, false)
                + "；" + frontLabel + " 高遗漏: " + formatRanked(frontOmission, frontMax, true)
                + "\n" + backLabel + " 高频: " + formatRanked(backFreq, backMax, false)
                + "；" + backLabel + " 高遗漏: " + formatRanked(backOmission, backMax, true);
    }

    private List<Integer> parseCsv(String csv) {
        List<Integer> result = new ArrayList<>();
        if (csv == null || csv.isBlank()) {
            return result;
        }
        for (String part : csv.split(",")) {
            try {
                result.add(Integer.parseInt(part.trim()));
            } catch (NumberFormatException ignored) {
                // 忽略非法项
            }
        }
        return result;
    }

    private String formatRanked(int[] values, int max, boolean omission) {
        List<Integer> numbers = new ArrayList<>();
        for (int n = 1; n <= max; n++) {
            numbers.add(n);
        }
        numbers.sort(Comparator.comparingInt((Integer n) -> values[n]).reversed().thenComparingInt(n -> n));
        return numbers.stream()
                .limit(6)
                .map(n -> n + (omission ? "(遗漏" + values[n] + "期)" : "(出现" + values[n] + "次)"))
                .collect(Collectors.joining("、"));
    }
}
