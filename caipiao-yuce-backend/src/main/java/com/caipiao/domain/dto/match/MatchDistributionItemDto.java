package com.caipiao.domain.dto.match;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "命中组合分布条目 DTO")
public class MatchDistributionItemDto {

    @Schema(description = "命中文案", example = "红球 5 个 + 蓝球 1 个")
    private String label;

    @Schema(description = "前区命中个数")
    private Integer frontMatch;

    @Schema(description = "后区命中个数")
    private Integer backMatch;

    @Schema(description = "出现期数")
    private Integer count;
}
