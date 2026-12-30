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
@Schema(description = "大模型连通性检测结果响应 DTO")
public class LlmCheckResultResponseDto {

    @Schema(description = "大模型是否真实连通并可用", example = "true")
    private Boolean available;

    @Schema(description = "大模型厂商标识", example = "DEEPSEEK")
    private String provider;

    @Schema(description = "实际测试的模型名称", example = "deepseek-chat")
    private String modelName;

    @Schema(description = "实际测试的 API Base URL", example = "https://api.deepseek.com/v1")
    private String baseUrl;

    @Schema(description = "API 请求往返耗时 (毫秒)", example = "350")
    private Long responseTimeMs;

    @Schema(description = "检测状态说明或错误原因", example = "大模型握手成功，连通正常！")
    private String message;
}
