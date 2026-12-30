package com.caipiao.domain.dto.push;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
@Schema(description = "删除定时预测推送规则入参 DTO")
public class DeletePushRuleParamDto {

    @NotNull(message = "规则ID不能为空")
    @Schema(description = "规则ID", example = "1")
    private Long id;
}
