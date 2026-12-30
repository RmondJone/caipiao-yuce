package com.caipiao.domain.dto.push;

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
@Schema(description = "号码簿中奖通知条目 DTO")
public class PushWinNumberDto {

    @Schema(description = "号码簿记录ID")
    private Long numberId;

    @Schema(description = "彩票类型")
    private String lotteryType;

    @Schema(description = "彩票类型名称")
    private String lotteryTypeName;

    @Schema(description = "中奖期号")
    private String issue;

    @Schema(description = "开奖日期")
    private String drawDate;

    @Schema(description = "号码前区")
    private List<Integer> frontNumbers;

    @Schema(description = "号码后区")
    private List<Integer> backNumbers;

    @Schema(description = "开奖前区号码")
    private List<Integer> drawFrontNumbers;

    @Schema(description = "开奖后区号码")
    private List<Integer> drawBackNumbers;

    @Schema(description = "前区命中个数")
    private Integer matchedFrontCount;

    @Schema(description = "后区命中个数")
    private Integer matchedBackCount;

    @Schema(description = "中奖奖级")
    private String prizeLevel;

    @Schema(description = "命中规则说明")
    private String prizeRule;

    @Schema(description = "号码备注")
    private String note;
}
