package com.caipiao.domain.dto.lottery;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
@Schema(description = "开奖记录分页查询入参 DTO")
public class LotteryDrawPageParamDto {

    @NotBlank(message = "彩票类型不能为空")
    @Schema(description = "彩票类型", example = "SSQ")
    private String lotteryType;

    @Schema(description = "页码 (从1开始)", example = "1")
    private Integer page = 1;

    @Schema(description = "每页条数", example = "20")
    private Integer size = 20;
}
