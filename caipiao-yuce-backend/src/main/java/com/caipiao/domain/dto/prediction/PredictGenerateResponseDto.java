package com.caipiao.domain.dto.prediction;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "下期预测生成响应 DTO")
public class PredictGenerateResponseDto {

    @Schema(description = "预测记录ID")
    private Long predictionId;

    @Schema(description = "彩票类型")
    private String lotteryType;

    @Schema(description = "彩票类型名称")
    private String lotteryTypeName;

    @Schema(description = "预测目标期号")
    private String targetIssue;

    @Schema(description = "本地预测引擎说明")
    private String localEngineDesc;

    @Schema(description = "样本期数")
    private Integer sampleCount;

    @Schema(description = "最终推荐前区号码")
    private List<Integer> recommendedFrontNumbers;

    @Schema(description = "最终推荐后区号码")
    private List<Integer> recommendedBackNumbers;

    @Schema(description = "本地算法候选列表")
    private List<PredictionCandidateDto> localCandidates;

    @Schema(description = "前区号码统计")
    private List<NumberStatDto> frontStats;

    @Schema(description = "后区号码统计")
    private List<NumberStatDto> backStats;

    @Schema(description = "是否使用了 LLM 融合")
    private Boolean llmUsed;

    @Schema(description = "大模型厂商")
    private String llmProvider;

    @Schema(description = "大模型模型名称")
    private String llmModel;

    @Schema(description = "大模型预测结果 (未使用时为空)")
    private LlmPredictionDto llmResult;

    @Schema(description = "用户自定义预测提示词")
    private String llmPrompt;

    @Schema(description = "大模型原始返回内容")
    private String llmReply;

    @Schema(description = "大模型分析期数过大时的提示信息")
    private String llmHistoryWarning;

    @Schema(description = "大模型未使用/调用失败的原因")
    private String llmError;

    @Schema(description = "风险提示")
    private String disclaimer;

    @Schema(description = "创建时间")
    private String createTime;
}
