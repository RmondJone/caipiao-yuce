package com.caipiao.domain.dto.prize;

import com.caipiao.domain.dto.lottery.PrizeGradeDto;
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
@Schema(description = "中奖查询结果 DTO")
public class PrizeCheckResponseDto {

    @Schema(description = "彩票类型")
    private String lotteryType;

    @Schema(description = "彩票类型名称")
    private String lotteryTypeName;

    @Schema(description = "实际比对期号")
    private String issue;

    @Schema(description = "开奖日期")
    private String drawDate;

    @Schema(description = "用户号码前区")
    private List<Integer> userFrontNumbers;

    @Schema(description = "用户号码后区")
    private List<Integer> userBackNumbers;

    @Schema(description = "开奖号码前区")
    private List<Integer> drawFrontNumbers;

    @Schema(description = "开奖号码后区")
    private List<Integer> drawBackNumbers;

    @Schema(description = "命中前区号码")
    private List<Integer> matchedFrontNumbers;

    @Schema(description = "命中后区号码")
    private List<Integer> matchedBackNumbers;

    @Schema(description = "前区命中个数")
    private Integer matchedFrontCount;

    @Schema(description = "后区命中个数")
    private Integer matchedBackCount;

    @Schema(description = "是否中奖")
    private Boolean won;

    @Schema(description = "奖级名称", example = "三等奖")
    private String prizeLevel;

    @Schema(description = "命中说明")
    private String prizeRule;

    @Schema(description = "该期奖级明细")
    private List<PrizeGradeDto> prizeDetail;

    @Schema(description = "查询时间")
    private String checkedAt;
}
