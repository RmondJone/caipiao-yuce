package com.caipiao.domain.dto.lottery;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "开奖奖级明细 DTO")
public class PrizeGradeDto {

    @Schema(description = "奖级名称", example = "一等奖")
    private String level;

    @Schema(description = "中奖注数", example = "7")
    private String count;

    @Schema(description = "单注奖金", example = "7791586")
    private String amount;
}
