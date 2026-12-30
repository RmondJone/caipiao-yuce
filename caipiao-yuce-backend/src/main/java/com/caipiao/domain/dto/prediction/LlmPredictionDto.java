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
@Schema(description = "大模型融合预测结果 DTO")
public class LlmPredictionDto {

    @Schema(description = "大模型推荐前区号码")
    private List<Integer> frontNumbers;

    @Schema(description = "大模型推荐后区号码")
    private List<Integer> backNumbers;

    @Schema(description = "大模型置信度 (0~100)")
    private Integer confidence;

    @Schema(description = "大模型分析理由")
    private String reasoning;

    @Schema(description = "大模型备选组合")
    private List<NumberCombinationDto> alternatives;

    @Schema(description = "实际使用的厂商")
    private String provider;

    @Schema(description = "实际使用的模型")
    private String model;
}
