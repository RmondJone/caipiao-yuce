package com.caipiao.domain.dto.number;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
@Schema(description = "删除用户号码入参 DTO")
public class DeleteUserNumberParamDto {

    @NotNull(message = "号码记录ID不能为空")
    @Schema(description = "号码记录ID")
    private Long id;
}
