package com.caipiao.domain.dto.push;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import lombok.Data;

@Data
@Schema(description = "保存推送渠道配置入参 DTO")
public class SavePushChannelConfigParamDto {

    @Valid
    @Schema(description = "钉钉机器人配置 (为空则不改动)")
    private PushChannelParamDto dingtalk;

    @Valid
    @Schema(description = "飞书机器人配置 (为空则不改动)")
    private PushChannelParamDto feishu;

    @Data
    @Schema(description = "推送渠道配置入参 DTO")
    public static class PushChannelParamDto {

        @Schema(description = "Webhook 地址 (为空或包含掩码则保持原值不变)")
        private String webhook;

        @Schema(description = "加签密钥 (为空则保持原值不变)")
        private String secret;

        @Schema(description = "是否清空已保存的加签密钥", example = "false")
        private Boolean clearSecret = false;
    }
}
