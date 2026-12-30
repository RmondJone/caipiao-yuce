package com.caipiao.domain.dto.config;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "大模型厂商接入配置项 DTO")
public class LlmProviderItemDto {

    @Schema(description = "厂商标识", example = "DEEPSEEK")
    private String provider;

    @Schema(description = "厂商展示名称", example = "DeepSeek")
    private String displayName;

    @Schema(description = "API Key 配置键", example = "DEEPSEEK_API_KEY")
    private String apiKeyConfigKey;

    @Schema(description = "Base URL 配置键", example = "DEEPSEEK_BASE_URL")
    private String baseUrlConfigKey;

    @Schema(description = "模型名配置键", example = "DEEPSEEK_MODEL_NAME")
    private String modelConfigKey;

    @Schema(description = "脱敏后的已配置 API Key")
    private String apiKeyMasked;

    @Schema(description = "是否已配置 API Key", example = "true")
    private Boolean apiKeyConfigured;

    @Schema(description = "当前 Base URL", example = "https://api.deepseek.com/v1")
    private String baseUrl;

    @Schema(description = "当前模型名称", example = "deepseek-chat")
    private String modelName;

    @Schema(description = "厂商默认 Base URL")
    private String defaultBaseUrl;

    @Schema(description = "厂商默认模型名称")
    private String defaultModel;
}
