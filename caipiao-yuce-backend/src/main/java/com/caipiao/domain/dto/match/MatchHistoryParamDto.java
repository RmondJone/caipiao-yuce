package com.caipiao.domain.dto.match;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

@Data
@Schema(description = "号码与历史开奖匹配查询入参 DTO")
public class MatchHistoryParamDto {

    @NotBlank(message = "彩票类型不能为空")
    @Schema(description = "彩票类型: SSQ / DLT", example = "SSQ")
    private String lotteryType;

    @NotEmpty(message = "前区号码不能为空")
    @Schema(description = "待匹配的前区号码")
    private List<Integer> frontNumbers;

    @NotEmpty(message = "后区号码不能为空")
    @Schema(description = "待匹配的后区号码")
    private List<Integer> backNumbers;

    @Schema(description = "只匹配最近 N 期 (0 或空表示全部历史)", example = "100")
    private Integer lastN = 0;

    @Schema(description = "最小前区命中个数过滤 (默认0)", example = "3")
    private Integer minFrontMatch = 0;

    @Schema(description = "最小后区命中个数过滤 (默认0)", example = "0")
    private Integer minBackMatch = 0;
}
