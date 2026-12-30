package com.caipiao.domain.dto.push;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

import java.util.List;

@Data
@Schema(description = "保存定时预测推送配置入参 DTO")
public class SavePushConfigParamDto {

    @Schema(description = "定时预测推送总开关", example = "true")
    private Boolean enabled = false;

    @Pattern(regexp = "^([01]\\d|2[0-3]):[0-5]\\d$", message = "推送时间格式需为 HH:mm，例如 09:00")
    @Schema(description = "每日推送时间 (HH:mm，24小时制)", example = "09:00")
    private String pushTime = "09:00";

    @Schema(description = "参与定时预测推送的彩种列表: SSQ / DLT", example = "[\"SSQ\",\"DLT\"]")
    private List<String> lotteryTypes;

    @Schema(description = "定时预测是否启用大模型融合分析", example = "true")
    private Boolean includeLlm = true;

    @Min(value = 1, message = "本地候选注数最少为 1")
    @Max(value = 10, message = "本地候选注数最多为 10")
    @Schema(description = "定时预测本地候选注数 (1~10)", example = "5")
    private Integer candidateCount = 5;

    @Valid
    @Schema(description = "钉钉机器人配置 (为空则不改动)")
    private PushChannelParamDto dingtalk;

    @Valid
    @Schema(description = "飞书机器人配置 (为空则不改动)")
    private PushChannelParamDto feishu;

    @Data
    @Schema(description = "推送渠道配置入参 DTO")
    public static class PushChannelParamDto {

        @Schema(description = "是否启用该渠道", example = "true")
        private Boolean enabled = false;

        @Schema(description = "Webhook 地址 (为空或包含掩码则保持原值不变)")
        private String webhook;

        @Schema(description = "加签密钥 (为空则保持原值不变)")
        private String secret;

        @Schema(description = "是否清空已保存的加签密钥", example = "false")
        private Boolean clearSecret = false;
    }
}
