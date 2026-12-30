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

    @Schema(description = "目标期号是否已开奖")
    private Boolean drawn;

    @Schema(description = "是否中奖（未开奖时为 false）")
    private Boolean won;

    @Schema(description = "中奖奖级", example = "三等奖")
    private String prizeLevel;

    @Schema(description = "中奖规则说明")
    private String prizeRule;

    @Schema(description = "命中开奖前区号码")
    private List<Integer> matchedFrontNumbers;

    @Schema(description = "命中开奖后区号码")
    private List<Integer> matchedBackNumbers;

    @Schema(description = "前区命中个数")
    private Integer matchedFrontCount;

    @Schema(description = "后区命中个数")
    private Integer matchedBackCount;
}
