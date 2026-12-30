package com.caipiao.service;

import com.caipiao.common.exception.BusinessException;
import com.caipiao.common.response.ResultCode;
import com.caipiao.config.dynamic.DynamicConfigService;
import com.caipiao.domain.dto.push.PushConfigResponseDto;
import com.caipiao.domain.dto.push.SavePushConfigParamDto;
import com.caipiao.lottery.LotteryType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class PushConfigService {

    public static final String CHANNEL_DINGTALK = "DINGTALK";
    public static final String CHANNEL_FEISHU = "FEISHU";
    public static final String CONFIG_GROUP = "PUSH";

    private static final String KEY_ENABLED = "PUSH_ENABLED";
    private static final String KEY_TIME = "PUSH_TIME";
    private static final String KEY_LOTTERY_TYPES = "PUSH_LOTTERY_TYPES";
    private static final String KEY_INCLUDE_LLM = "PUSH_INCLUDE_LLM";
    private static final String KEY_CANDIDATE_COUNT = "PUSH_CANDIDATE_COUNT";
    private static final String KEY_DINGTALK_ENABLED = "PUSH_DINGTALK_ENABLED";
    private static final String KEY_DINGTALK_WEBHOOK = "PUSH_DINGTALK_WEBHOOK";
    private static final String KEY_DINGTALK_SECRET = "PUSH_DINGTALK_SECRET";
    private static final String KEY_FEISHU_ENABLED = "PUSH_FEISHU_ENABLED";
    private static final String KEY_FEISHU_WEBHOOK = "PUSH_FEISHU_WEBHOOK";
    private static final String KEY_FEISHU_SECRET = "PUSH_FEISHU_SECRET";
    private static final String KEY_LAST_TIME = "PUSH_LAST_TIME";
    private static final String KEY_LAST_RESULT = "PUSH_LAST_RESULT";

    private static final String DEFAULT_PUSH_TIME = "09:00";
    private static final String DEFAULT_LOTTERY_TYPES = "SSQ,DLT";
    private static final String MASK_PLACEHOLDER = "******";

    private final DynamicConfigService configService;

    public boolean isEnabled() {
        return "true".equalsIgnoreCase(configService.getConfig(KEY_ENABLED, "false").trim());
    }

    public String getPushTime() {
        String value = configService.getConfig(KEY_TIME, DEFAULT_PUSH_TIME).trim();
        return value.isEmpty() ? DEFAULT_PUSH_TIME : value;
    }

    public List<LotteryType> getLotteryTypes() {
        String raw = configService.getConfig(KEY_LOTTERY_TYPES, DEFAULT_LOTTERY_TYPES);
        return parseLotteryTypes(raw);
    }

    public boolean isIncludeLlm() {
        return "true".equalsIgnoreCase(configService.getConfig(KEY_INCLUDE_LLM, "true").trim());
    }

    public int getCandidateCount() {
        String raw = configService.getConfig(KEY_CANDIDATE_COUNT, "5").trim();
        try {
            return Math.max(1, Math.min(Integer.parseInt(raw), 10));
        } catch (NumberFormatException e) {
            return 5;
        }
    }

    public boolean isDingTalkEnabled() {
        return "true".equalsIgnoreCase(configService.getConfig(KEY_DINGTALK_ENABLED, "false").trim());
    }

    public boolean isFeishuEnabled() {
        return "true".equalsIgnoreCase(configService.getConfig(KEY_FEISHU_ENABLED, "false").trim());
    }

    public String getDingTalkWebhook() {
        return configService.getConfig(KEY_DINGTALK_WEBHOOK, "").trim();
    }

    public String getDingTalkSecret() {
        return configService.getConfig(KEY_DINGTALK_SECRET, "").trim();
    }

    public String getFeishuWebhook() {
        return configService.getConfig(KEY_FEISHU_WEBHOOK, "").trim();
    }

    public String getFeishuSecret() {
        return configService.getConfig(KEY_FEISHU_SECRET, "").trim();
    }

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
            return getDingTalkWebhook();
        }
        if (CHANNEL_FEISHU.equals(channel)) {
            return getFeishuWebhook();
        }
        return "";
    }

    public String getChannelSecret(String channel) {
        if (CHANNEL_DINGTALK.equals(channel)) {
            return getDingTalkSecret();
        }
        if (CHANNEL_FEISHU.equals(channel)) {
            return getFeishuSecret();
        }
        return "";
    }

    public boolean isChannelEnabled(String channel) {
        if (CHANNEL_DINGTALK.equals(channel)) {
            return isDingTalkEnabled();
        }
        if (CHANNEL_FEISHU.equals(channel)) {
            return isFeishuEnabled();
        }
        return false;
    }

    public PushConfigResponseDto getConfig() {
        List<PushConfigResponseDto.PushChannelConfigDto> channels = new ArrayList<>();
        channels.add(buildChannelDto(CHANNEL_DINGTALK, getDingTalkWebhook(), getDingTalkSecret()));
        channels.add(buildChannelDto(CHANNEL_FEISHU, getFeishuWebhook(), getFeishuSecret()));

        List<String> lotteryTypes = new ArrayList<>();
        for (LotteryType type : getLotteryTypes()) {
            lotteryTypes.add(type.getCode());
        }

        return PushConfigResponseDto.builder()
                .enabled(isEnabled())
                .pushTime(getPushTime())
                .lotteryTypes(lotteryTypes)
                .includeLlm(isIncludeLlm())
                .candidateCount(getCandidateCount())
                .channels(channels)
                .lastPushTime(configService.getConfig(KEY_LAST_TIME, ""))
                .lastPushResult(configService.getConfig(KEY_LAST_RESULT, ""))
                .build();
    }

    public void saveConfig(SavePushConfigParamDto param) {
        String pushTime = param.getPushTime() == null || param.getPushTime().isBlank()
                ? DEFAULT_PUSH_TIME : param.getPushTime().trim();
        List<LotteryType> types = resolveSaveLotteryTypes(param.getLotteryTypes());
        List<String> typeCodes = new ArrayList<>();
        for (LotteryType type : types) {
            typeCodes.add(type.getCode());
        }

        boolean dingtalkEnabled = param.getDingtalk() != null && Boolean.TRUE.equals(param.getDingtalk().getEnabled());
        boolean feishuEnabled = param.getFeishu() != null && Boolean.TRUE.equals(param.getFeishu().getEnabled());

        String dingtalkWebhook = resolveWebhookValue(param.getDingtalk(), getDingTalkWebhook());
        String feishuWebhook = resolveWebhookValue(param.getFeishu(), getFeishuWebhook());

        if (Boolean.TRUE.equals(param.getEnabled())) {
            boolean anyChannelReady = (dingtalkEnabled && !dingtalkWebhook.isBlank())
                    || (feishuEnabled && !feishuWebhook.isBlank());
            if (!anyChannelReady) {
                throw new BusinessException(ResultCode.BAD_REQUEST.getCode(),
                        "开启定时推送前，请至少启用一个渠道并填写对应的 Webhook 地址");
            }
        } else if (dingtalkEnabled && dingtalkWebhook.isBlank()) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "钉钉渠道已启用，请填写钉钉 Webhook 地址");
        } else if (feishuEnabled && feishuWebhook.isBlank()) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "飞书渠道已启用，请填写飞书 Webhook 地址");
        }

        configService.updateConfig(CONFIG_GROUP, KEY_ENABLED, String.valueOf(Boolean.TRUE.equals(param.getEnabled())), false,
                "定时预测推送总开关: true/false");
        configService.updateConfig(CONFIG_GROUP, KEY_TIME, pushTime, false, "每日定时预测推送时间 (HH:mm)");
        configService.updateConfig(CONFIG_GROUP, KEY_LOTTERY_TYPES, String.join(",", typeCodes), false,
                "定时预测推送的彩种列表 (逗号分隔)");
        configService.updateConfig(CONFIG_GROUP, KEY_INCLUDE_LLM,
                String.valueOf(param.getIncludeLlm() == null || param.getIncludeLlm()), false,
                "定时预测是否启用大模型融合分析: true/false");
        int candidateCount = param.getCandidateCount() == null
                ? 5 : Math.max(1, Math.min(param.getCandidateCount(), 10));
        configService.updateConfig(CONFIG_GROUP, KEY_CANDIDATE_COUNT, String.valueOf(candidateCount), false,
                "定时预测本地候选注数 (1~10)");

        configService.updateConfig(CONFIG_GROUP, KEY_DINGTALK_ENABLED, String.valueOf(dingtalkEnabled), false,
                "是否启用钉钉机器人推送: true/false");
        saveWebhookValue(KEY_DINGTALK_WEBHOOK, param.getDingtalk(), "钉钉自定义机器人 Webhook 地址");
        saveSecretValue(KEY_DINGTALK_SECRET, param.getDingtalk(), "钉钉机器人加签密钥 (可空)");

        configService.updateConfig(CONFIG_GROUP, KEY_FEISHU_ENABLED, String.valueOf(feishuEnabled), false,
                "是否启用飞书机器人推送: true/false");
        saveWebhookValue(KEY_FEISHU_WEBHOOK, param.getFeishu(), "飞书自定义机器人 Webhook 地址");
        saveSecretValue(KEY_FEISHU_SECRET, param.getFeishu(), "飞书机器人签名校验密钥 (可空)");

        log.info("定时预测推送配置已更新: enabled={}, time={}, types={}, dingtalk={}, feishu={}",
                param.getEnabled(), pushTime, typeCodes, dingtalkEnabled, feishuEnabled);
    }

    public void recordLastPush(String executedAt, String resultSummary) {
        configService.updateConfig(CONFIG_GROUP, KEY_LAST_TIME, executedAt, false, "最近一次预测推送执行时间");
        configService.updateConfig(CONFIG_GROUP, KEY_LAST_RESULT, resultSummary, false, "最近一次预测推送执行结果摘要");
    }

    public List<String> getEnabledChannels() {
        List<String> channels = new ArrayList<>();
        if (isDingTalkEnabled() && !getDingTalkWebhook().isBlank()) {
            channels.add(CHANNEL_DINGTALK);
        }
        if (isFeishuEnabled() && !getFeishuWebhook().isBlank()) {
            channels.add(CHANNEL_FEISHU);
        }
        return channels;
    }

    private PushConfigResponseDto.PushChannelConfigDto buildChannelDto(String channel, String webhook, String secret) {
        return PushConfigResponseDto.PushChannelConfigDto.builder()
                .channel(channel)
                .displayName(getChannelDisplayName(channel))
                .enabled(isChannelEnabled(channel))
                .webhookConfigured(!webhook.isBlank())
                .webhookMasked(maskUrl(webhook))
                .secretConfigured(!secret.isBlank())
                .build();
    }

    private void saveWebhookValue(String key, SavePushConfigParamDto.PushChannelParamDto channelParam, String description) {
        if (channelParam == null) {
            return;
        }
        String input = channelParam.getWebhook();
        boolean provided = input != null && !input.isBlank() && !input.contains(MASK_PLACEHOLDER);
        if (provided) {
            configService.updateConfig(CONFIG_GROUP, key, input.trim(), true, description);
        }
    }

    private void saveSecretValue(String key, SavePushConfigParamDto.PushChannelParamDto channelParam, String description) {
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

    private String resolveWebhookValue(SavePushConfigParamDto.PushChannelParamDto channelParam, String existing) {
        if (channelParam == null) {
            return "";
        }
        String input = channelParam.getWebhook();
        if (input != null && !input.isBlank() && !input.contains(MASK_PLACEHOLDER)) {
            return input.trim();
        }
        return existing;
    }

    private List<LotteryType> resolveSaveLotteryTypes(List<String> inputTypes) {
        if (inputTypes == null || inputTypes.isEmpty()) {
            return Arrays.asList(LotteryType.SSQ, LotteryType.DLT);
        }
        Set<LotteryType> resolved = new LinkedHashSet<>();
        for (String code : inputTypes) {
            resolved.add(LotteryType.fromCode(code));
        }
        if (resolved.isEmpty()) {
            return Arrays.asList(LotteryType.SSQ, LotteryType.DLT);
        }
        return new ArrayList<>(resolved);
    }

    private List<LotteryType> parseLotteryTypes(String raw) {
        Set<LotteryType> result = new LinkedHashSet<>();
        if (raw != null && !raw.isBlank()) {
            for (String part : raw.split(",")) {
                String code = part.trim().toUpperCase(Locale.ROOT);
                if (code.isEmpty()) {
                    continue;
                }
                try {
                    result.add(LotteryType.fromCode(code));
                } catch (Exception ignored) {
                    log.warn("忽略非法的定时推送彩种配置: {}", code);
                }
            }
        }
        if (result.isEmpty()) {
            result.add(LotteryType.SSQ);
            result.add(LotteryType.DLT);
        }
        return new ArrayList<>(result);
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
