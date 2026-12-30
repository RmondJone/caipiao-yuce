package com.caipiao.domain.dto.push;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
@Schema(description = "立即执行预测推送入参 DTO")
public class PushExecuteParamDto {

    @NotNull(message = "规则ID不能为空")
    @Schema(description = "要执行的推送规则ID", example = "1")
    private Long ruleId;
}
