package com.caipiao.domain.dto.push;

import com.caipiao.domain.dto.prediction.NumberCombinationDto;
import com.caipiao.domain.dto.prediction.PredictionCandidateDto;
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
@Schema(description = "定时推送预测结果条目 DTO")
public class PushLotteryResultDto {

    @Schema(description = "彩票类型编码", example = "SSQ")
    private String lotteryType;

    @Schema(description = "彩票类型名称", example = "双色球")
    private String lotteryTypeName;

    @Schema(description = "预测目标期号", example = "2026151")
    private String targetIssue;

    @Schema(description = "推荐前区号码")
    private List<Integer> frontNumbers;

    @Schema(description = "推荐后区号码")
    private List<Integer> backNumbers;

    @Schema(description = "本地预测引擎说明")
    private String localEngineDesc;

    @Schema(description = "是否使用大模型融合")
    private Boolean llmUsed;

    @Schema(description = "大模型厂商")
    private String llmProvider;

    @Schema(description = "大模型名称")
    private String llmModel;

    @Schema(description = "大模型置信度 0-100")
    private Integer llmConfidence;

    @Schema(description = "大模型分析理由")
    private String llmReasoning;

    @Schema(description = "大模型未使用或调用失败原因")
    private String llmError;

    @Schema(description = "大模型备选组合")
    private List<NumberCombinationDto> alternatives;

    @Schema(description = "合并后的推荐号码（大模型推荐 + 号码簿 + 本地候选补足，最多5注，已去重）")
    private List<NumberCombinationDto> recommendedNumbers;

    @Schema(description = "本地算法候选列表")
    private List<PredictionCandidateDto> localCandidates;

    @Schema(description = "本次预测是否成功")
    private Boolean success;

    @Schema(description = "预测失败原因 (成功时为空)")
    private String errorMessage;
}
