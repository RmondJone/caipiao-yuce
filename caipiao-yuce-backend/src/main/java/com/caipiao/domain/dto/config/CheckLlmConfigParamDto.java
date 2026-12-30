package com.caipiao.domain.dto.config;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "大模型连通性检测入参 DTO")
public class CheckLlmConfigParamDto {

    @NotBlank(message = "大模型厂商标识不能为空")
    @Schema(description = "大模型厂商标识", example = "DEEPSEEK")
    private String provider;

    @Schema(description = "待测试的 API Key (为空或含掩码时读取数据库已配置的 Key)")
    private String apiKey;

    @Schema(description = "待测试的模型名称 (为空时读取已配置的模型或厂商默认模型)")
    private String modelName;

    @Schema(description = "待测试的 API Base URL (为空时读取已配置地址或厂商默认地址)")
    private String baseUrl;
}
