package com.caipiao.domain.dto.prediction;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "单个号码统计 DTO")
public class NumberStatDto {

    @Schema(description = "号码")
    private Integer number;

    @Schema(description = "近期出现次数")
    private Integer frequency;

    @Schema(description = "当前遗漏期数")
    private Integer omission;

    @Schema(description = "冷热标签: 热 / 温 / 冷")
    private String level;
}
