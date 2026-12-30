package com.caipiao.domain.dto.prediction;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
@Schema(description = "预测历史详情查询入参 DTO")
public class PredictionHistoryDetailParamDto {

    @NotNull(message = "预测记录ID不能为空")
    @Schema(description = "预测记录ID", example = "1")
    private Long id;
}
