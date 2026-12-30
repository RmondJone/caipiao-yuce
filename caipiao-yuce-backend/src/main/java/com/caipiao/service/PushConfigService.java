package com.caipiao.service;

import com.caipiao.config.dynamic.DynamicConfigService;
import com.caipiao.domain.dto.push.PushConfigResponseDto;
import com.caipiao.domain.dto.push.SavePushChannelConfigParamDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class PushConfigService {

    public static final String CHANNEL_DINGTALK = "DINGTALK";
    public static final String CHANNEL_FEISHU = "FEISHU";
    public static final String CONFIG_GROUP = "PUSH";

    private static final String KEY_DINGTALK_WEBHOOK = "PUSH_DINGTALK_WEBHOOK";
    private static final String KEY_DINGTALK_SECRET = "PUSH_DINGTALK_SECRET";
    private static final String KEY_FEISHU_WEBHOOK = "PUSH_FEISHU_WEBHOOK";
    private static final String KEY_FEISHU_SECRET = "PUSH_FEISHU_SECRET";
    private static final String MASK_PLACEHOLDER = "******";

    private final DynamicConfigService configService;

    public String getChannelDisplayName(String channel) {
        if (CHANNEL_DINGTALK.equals(channel)) {
            return "钉钉";
        }
        if (CHANNEL_FEISHU.equals(channel)) {
            return "飞书";
        }
        return channel;
    }

    public String getChannelWebhook(String channel) {
        if (CHANNEL_DINGTALK.equals(channel)) {
            return configService.getConfig(KEY_DINGTALK_WEBHOOK, "").trim();
        }
        if (CHANNEL_FEISHU.equals(channel)) {
            return configService.getConfig(KEY_FEISHU_WEBHOOK, "").trim();
        }
        return "";
    }

    public String getChannelSecret(String channel) {
        if (CHANNEL_DINGTALK.equals(channel)) {
            return configService.getConfig(KEY_DINGTALK_SECRET, "").trim();
        }
        if (CHANNEL_FEISHU.equals(channel)) {
            return configService.getConfig(KEY_FEISHU_SECRET, "").trim();
        }
        return "";
    }

    public boolean isChannelConfigured(String channel) {
        return !getChannelWebhook(channel).isBlank();
    }

    // 注释：获取所有已配置 Webhook 的可用推送渠道
    // 时间：2026/12/30 23:40
    public List<String> getConfiguredChannels() {
        List<String> channels = new ArrayList<>();
        if (isChannelConfigured(CHANNEL_DINGTALK)) {
            channels.add(CHANNEL_DINGTALK);
        }
        if (isChannelConfigured(CHANNEL_FEISHU)) {
            channels.add(CHANNEL_FEISHU);
        }
        return channels;
    }

    public List<PushConfigResponseDto.PushChannelConfigDto> getChannels() {
        List<PushConfigResponseDto.PushChannelConfigDto> channels = new ArrayList<>();
        channels.add(buildChannelDto(CHANNEL_DINGTALK));
        channels.add(buildChannelDto(CHANNEL_FEISHU));
        return channels;
    }

    public void saveChannels(SavePushChannelConfigParamDto param) {
        saveWebhookValue(KEY_DINGTALK_WEBHOOK, param.getDingtalk(), "钉钉自定义机器人 Webhook 地址");
        saveSecretValue(KEY_DINGTALK_SECRET, param.getDingtalk(), "钉钉机器人加签密钥 (可空)");
        saveWebhookValue(KEY_FEISHU_WEBHOOK, param.getFeishu(), "飞书自定义机器人 Webhook 地址");
        saveSecretValue(KEY_FEISHU_SECRET, param.getFeishu(), "飞书机器人签名校验密钥 (可空)");
        log.info("推送渠道配置已更新");
    }

    private PushConfigResponseDto.PushChannelConfigDto buildChannelDto(String channel) {
        String webhook = getChannelWebhook(channel);
        String secret = getChannelSecret(channel);
        return PushConfigResponseDto.PushChannelConfigDto.builder()
                .channel(channel)
                .displayName(getChannelDisplayName(channel))
                .webhookConfigured(!webhook.isBlank())
                .webhookMasked(maskUrl(webhook))
                .webhook(webhook)
                .secretConfigured(!secret.isBlank())
                .secret(secret)
                .build();
    }

    private void saveWebhookValue(String key, SavePushChannelConfigParamDto.PushChannelParamDto channelParam,
                                  String description) {
        if (channelParam == null) {
            return;
        }
        String input = channelParam.getWebhook();
        boolean provided = input != null && !input.isBlank() && !input.contains(MASK_PLACEHOLDER);
        if (provided) {
            configService.updateConfig(CONFIG_GROUP, key, input.trim(), true, description);
        }
    }

    private void saveSecretValue(String key, SavePushChannelConfigParamDto.PushChannelParamDto channelParam,
                                 String description) {
        if (channelParam == null) {
            return;
        }
        String input = channelParam.getSecret();
        if (Boolean.TRUE.equals(channelParam.getClearSecret())) {
            configService.updateConfig(CONFIG_GROUP, key, "", true, description);
            return;
        }
        boolean provided = input != null && !input.isBlank() && !input.contains(MASK_PLACEHOLDER);
        if (provided) {
            configService.updateConfig(CONFIG_GROUP, key, input.trim(), true, description);
        }
    }

    private String maskUrl(String url) {
        if (url == null || url.isBlank()) {
            return "";
        }
        try {
            URI uri = URI.create(url);
            String scheme = uri.getScheme() == null ? "https" : uri.getScheme();
            String host = uri.getHost() == null ? "" : uri.getHost();
            return scheme + "://" + host + "/" + MASK_PLACEHOLDER;
        } catch (Exception e) {
            return MASK_PLACEHOLDER;
        }
    }
}
