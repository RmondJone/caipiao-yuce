package com.caipiao.domain.dto.config;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "大模型接入配置总览响应 DTO")
public class LlmProviderListResponseDto {

    @Schema(description = "是否启用大模型融合预测", example = "false")
    private Boolean llmEnabled;

    @Schema(description = "当前启用的厂商标识", example = "MINIMAX")
    private String activeProvider;

    @Schema(description = "大模型思考强度: low / medium / high", example = "low")
    private String thinkingEffort;

    @Schema(description = "所有支持的大模型厂商配置")
    private List<LlmProviderItemDto> providers;
}
