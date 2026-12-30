package com.caipiao.domain.dto.match;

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
@Schema(description = "历史匹配明细记录 DTO")
public class MatchRecordDto {

    @Schema(description = "开奖期号")
    private String issue;

    @Schema(description = "开奖日期")
    private String drawDate;

    @Schema(description = "开奖前区号码")
    private List<Integer> drawFrontNumbers;

    @Schema(description = "开奖后区号码")
    private List<Integer> drawBackNumbers;

    @Schema(description = "命中的前区号码")
    private List<Integer> matchedFrontNumbers;

    @Schema(description = "命中的后区号码")
    private List<Integer> matchedBackNumbers;

    @Schema(description = "前区命中个数")
    private Integer matchedFrontCount;

    @Schema(description = "后区命中个数")
    private Integer matchedBackCount;

    @Schema(description = "对应奖级")
    private String prizeLevel;

    @Schema(description = "是否达到中奖条件")
    private Boolean won;
}
