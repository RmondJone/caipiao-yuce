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
@Schema(description = "预测历史记录 DTO")
public class PredictionRecordResponseDto {

    @Schema(description = "记录ID")
    private Long id;

    @Schema(description = "彩票类型")
    private String lotteryType;

    @Schema(description = "彩票类型名称")
    private String lotteryTypeName;

    @Schema(description = "预测目标期号")
    private String targetIssue;

    @Schema(description = "推荐前区号码")
    private List<Integer> frontNumbers;

    @Schema(description = "推荐后区号码")
    private List<Integer> backNumbers;

    @Schema(description = "是否使用 LLM")
    private Boolean llmUsed;

    @Schema(description = "大模型厂商")
    private String llmProvider;

    @Schema(description = "大模型名称")
    private String llmModel;

    @Schema(description = "大模型置信度")
    private Integer llmConfidence;

    @Schema(description = "大模型理由")
    private String llmReasoning;

    @Schema(description = "本地候选列表")
    private List<PredictionCandidateDto> localCandidates;

    @Schema(description = "创建时间")
    private String createTime;
}
