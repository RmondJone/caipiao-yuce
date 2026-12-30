package com.caipiao.domain.dto.number;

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
@Schema(description = "用户常用号码响应 DTO")
public class UserNumberResponseDto {

    @Schema(description = "记录ID")
    private Long id;

    @Schema(description = "彩票类型")
    private String lotteryType;

    @Schema(description = "彩票类型名称")
    private String lotteryTypeName;

    @Schema(description = "关联期号")
    private String issue;

    @Schema(description = "前区号码")
    private List<Integer> frontNumbers;

    @Schema(description = "后区号码")
    private List<Integer> backNumbers;

    @Schema(description = "备注")
    private String note;

    @Schema(description = "创建时间")
    private String createTime;

    @Schema(description = "最近一次中奖核验的开奖期号")
    private String lastCheckedIssue;

    @Schema(description = "最近一次核验是否中奖")
    private Boolean won;

    @Schema(description = "最近一次核验中奖奖级", example = "三等奖")
    private String prizeLevel;

    @Schema(description = "中奖核验时间")
    private String winCheckedTime;
}
