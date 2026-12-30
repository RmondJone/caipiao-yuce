package com.caipiao.domain.dto.prediction;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
@Schema(description = "生成下期预测入参 DTO")
public class PredictGenerateParamDto {

    @NotBlank(message = "彩票类型不能为空")
    @Schema(description = "彩票类型: SSQ / DLT", example = "SSQ")
    private String lotteryType;

    @Schema(description = "预测目标期号 (为空则根据最新一期自动推算下期)", example = "2026151")
    private String targetIssue;

    @Schema(description = "是否包含大模型融合分析 (默认 true；需系统已开启并配置 LLM)", example = "true")
    private Boolean includeLlm = true;

    @Schema(description = "本地候选注数 (1~10)", example = "5")
    private Integer candidateCount = 5;

    @Schema(description = "自定义预测提示词 (可选，将作为额外要求追加给大模型)", example = "重点关注冷号回补，蓝球优先选择小号")
    private String prompt;

    @Schema(description = "发送给大模型的开奖明细期数 (默认 200，建议不超过 200，过大时分析准确度与可信度会降低)", example = "200")
    private Integer llmHistoryCount = 200;
}
