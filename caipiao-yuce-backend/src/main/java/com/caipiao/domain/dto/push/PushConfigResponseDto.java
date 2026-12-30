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

    @Schema(description = "定时预测推送总开关")
    private Boolean enabled;

    @Schema(description = "每日推送时间 (HH:mm)", example = "09:00")
    private String pushTime;

    @Schema(description = "参与定时预测推送的彩种列表", example = "[\"SSQ\",\"DLT\"]")
    private List<String> lotteryTypes;

    @Schema(description = "定时预测是否启用大模型融合分析")
    private Boolean includeLlm;

    @Schema(description = "定时预测本地候选注数 (1~10)", example = "5")
    private Integer candidateCount;

    @Schema(description = "推送渠道配置列表")
    private List<PushChannelConfigDto> channels;

    @Schema(description = "最近一次预测推送执行时间", example = "2026-12-30 09:00:00")
    private String lastPushTime;

    @Schema(description = "最近一次预测推送执行结果摘要")
    private String lastPushResult;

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

        @Schema(description = "该渠道是否启用")
        private Boolean enabled;

        @Schema(description = "Webhook 是否已配置")
        private Boolean webhookConfigured;

        @Schema(description = "脱敏后的 Webhook 地址")
        private String webhookMasked;

        @Schema(description = "加签密钥是否已配置")
        private Boolean secretConfigured;
    }
}
