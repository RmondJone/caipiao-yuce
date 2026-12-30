package com.caipiao.domain.dto.prediction;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "预测历史查询入参 DTO")
public class PredictionHistoryParamDto {

    @Schema(description = "彩票类型 (为空查询全部)", example = "SSQ")
    private String lotteryType;

    @Schema(description = "页码", example = "1")
    private Integer page = 1;

    @Schema(description = "每页条数", example = "10")
    private Integer size = 10;
}
