package com.caipiao.domain.dto.prediction;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "清空预测历史入参 DTO")
public class PredictionHistoryClearParamDto {

    @Schema(description = "彩票类型 (为空则清空全部彩种历史)", example = "SSQ")
    private String lotteryType;
}
