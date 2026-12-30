package com.caipiao.domain.dto.lottery;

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
@Schema(description = "开奖记录响应 DTO")
public class LotteryDrawResponseDto {

    @Schema(description = "主键ID")
    private Long id;

    @Schema(description = "彩票类型", example = "SSQ")
    private String lotteryType;

    @Schema(description = "彩票类型名称", example = "双色球")
    private String lotteryTypeName;

    @Schema(description = "开奖期号", example = "2026150")
    private String issue;

    @Schema(description = "开奖日期", example = "2026-12-29")
    private String drawDate;

    @Schema(description = "前区号码", example = "[5,7,15,18,27,32]")
    private List<Integer> frontNumbers;

    @Schema(description = "后区号码", example = "[3]")
    private List<Integer> backNumbers;

    @Schema(description = "本期销售额")
    private String sales;

    @Schema(description = "奖池滚存")
    private String poolMoney;

    @Schema(description = "奖级明细")
    private List<PrizeGradeDto> prizeDetail;

    @Schema(description = "数据来源")
    private String source;

    @Schema(description = "更新时间")
    private String updateTime;
}
