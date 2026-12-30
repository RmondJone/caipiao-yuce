package com.caipiao.brain.prediction;

import com.caipiao.domain.dto.prediction.NumberStatDto;
import com.caipiao.domain.dto.prediction.PredictionCandidateDto;
import com.caipiao.domain.entity.LotteryDraw;
import com.caipiao.lottery.LotteryType;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Component
public class LlmPromptBuilder {

    public String buildSystemPrompt() {
        return "你是一名严谨的彩票数据分析师，只基于历史统计数据做娱乐性趋势分析。"
                + "彩票每期开奖均为独立随机事件，历史统计不能保证未来结果，你必须保持理性、不夸大预测能力。"
                + "你必须只输出一个合法 JSON 对象，不要输出 Markdown 代码块、解释文字、思考过程或额外符号。"
                + "JSON 必须一次性完整输出，字符串中的双引号必须转义，禁止在 JSON 前后添加任何说明。";
    }

    public String buildUserPrompt(
            LotteryType type,
            String targetIssue,
            List<LotteryDraw> recentDesc,
            LocalPredictionResult local,
            String customPrompt
    ) {
        StringBuilder sb = new StringBuilder();
        sb.append("请为【").append(type.getDisplayName()).append("】预测第 ").append(targetIssue).append(" 期号码。\n");
        sb.append("规则：").append(type.getDescription()).append("。\n");
        sb.append("号码格式：frontNumbers 为").append(type.getFrontLabel()).append(" ").append(type.getFrontCount())
                .append(" 个 1~").append(type.getFrontMax()).append(" 的互不相同号码；backNumbers 为")
                .append(type.getBackLabel()).append(" ").append(type.getBackCount()).append(" 个 1~")
                .append(type.getBackMax()).append(" 的互不相同号码。\n\n");

        sb.append("全部历史开奖（由新到旧，共 ").append(recentDesc.size()).append(" 期）：\n");
        for (LotteryDraw draw : recentDesc) {
            sb.append("第").append(draw.getIssue()).append("期: 前区[")
                    .append(draw.getFrontNumbers()).append("] 后区[")
                    .append(draw.getBackNumbers()).append("]\n");
        }

        sb.append("\n前区冷热统计：");
        sb.append(formatStats(local.getFrontStats(), type.getFrontLabel()));
        sb.append("\n后区冷热统计：");
        sb.append(formatStats(local.getBackStats(), type.getBackLabel()));
        sb.append("\n\n本地统计引擎候选：\n");
        for (PredictionCandidateDto candidate : local.getCandidates()) {
            sb.append("- [").append(candidate.getStrategyName()).append("] 前区")
                    .append(candidate.getFrontNumbers()).append(" 后区")
                    .append(candidate.getBackNumbers()).append(" 评分")
                    .append(candidate.getScore()).append("\n");
        }

        if (customPrompt != null && !customPrompt.isBlank()) {
            sb.append("\n用户自定义预测要求（请在遵守号码规则与 JSON 输出格式的前提下优先满足）：\n");
            sb.append(customPrompt.trim()).append("\n");
        }

        sb.append("\n请综合以上全部 ").append(recentDesc.size())
                .append(" 期历史开奖数据的冷热号、遗漏回补、奇偶与大小区间分布，给出你的推荐。输出 JSON 格式严格如下：\n");
        sb.append("{\"frontNumbers\":[...],\"backNumbers\":[...],\"confidence\":0到100的整数,")
                .append("\"reasoning\":\"不超过200字的中文分析理由\",\"alternatives\":[{\"frontNumbers\":[...],\"backNumbers\":[...]}]}\n");
        sb.append("alternatives 最多2组，可选。请务必确保号码个数、范围、去重全部符合规则。");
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
}
