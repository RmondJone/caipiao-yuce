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
@Schema(description = "彩种规则元数据 DTO")
public class LotteryTypeResponseDto {

    @Schema(description = "彩种编码", example = "SSQ")
    private String code;

    @Schema(description = "彩种名称", example = "双色球")
    private String displayName;

    @Schema(description = "前区名称", example = "红球")
    private String frontLabel;

    @Schema(description = "后区名称", example = "蓝球")
    private String backLabel;

    @Schema(description = "前区选号个数")
    private Integer frontCount;

    @Schema(description = "前区最大号码")
    private Integer frontMax;

    @Schema(description = "后区选号个数")
    private Integer backCount;

    @Schema(description = "后区最大号码")
    private Integer backMax;

    @Schema(description = "彩种说明")
    private String description;
}
