package com.caipiao.domain.dto.push;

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
@Schema(description = "定时预测推送配置响应 DTO")
public class PushConfigResponseDto {

    @Schema(description = "推送渠道配置列表（钉钉 / 飞书）")
    private List<PushChannelConfigDto> channels;

    @Schema(description = "定时预测推送规则列表")
    private List<PushRuleDto> rules;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "推送渠道配置条目 DTO")
    public static class PushChannelConfigDto {

        @Schema(description = "渠道编码: DINGTALK-钉钉, FEISHU-飞书", example = "DINGTALK")
        private String channel;

        @Schema(description = "渠道显示名称", example = "钉钉")
        private String displayName;

        @Schema(description = "Webhook 是否已配置")
        private Boolean webhookConfigured;

        @Schema(description = "脱敏后的 Webhook 地址")
        private String webhookMasked;

        @Schema(description = "当前已保存的 Webhook 地址 (用于表单回显)")
        private String webhook;

        @Schema(description = "加签密钥是否已配置")
        private Boolean secretConfigured;

        @Schema(description = "当前已保存的加签密钥 (用于表单回显)")
        private String secret;
    }
}
