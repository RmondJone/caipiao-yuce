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
@Schema(description = "预测号码候选 DTO")
public class PredictionCandidateDto {

    @Schema(description = "策略编码", example = "HOT")
    private String strategy;

    @Schema(description = "策略名称", example = "热号延续")
    private String strategyName;

    @Schema(description = "推荐前区号码")
    private List<Integer> frontNumbers;

    @Schema(description = "推荐后区号码")
    private List<Integer> backNumbers;

    @Schema(description = "综合评分 (0~100)")
    private Double score;

    @Schema(description = "策略说明")
    private String explanation;
}
