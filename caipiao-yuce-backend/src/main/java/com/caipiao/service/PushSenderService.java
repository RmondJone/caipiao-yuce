package com.caipiao.service;

import com.caipiao.domain.dto.push.PushChannelResultDto;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class PushSenderService {

    private static final MediaType JSON_MEDIA_TYPE = MediaType.parse("application/json; charset=utf-8");
    private static final String HMAC_SHA256 = "HmacSHA256";

    private final ObjectMapper objectMapper;

    private final OkHttpClient httpClient = new OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build();

    public PushChannelResultDto sendDingTalk(String webhook, String secret, String title, String markdown) {
        String displayName = "钉钉";
        if (webhook == null || webhook.isBlank()) {
            return buildResult(PushConfigService.CHANNEL_DINGTALK, displayName, false, "未配置钉钉 Webhook 地址");
        }
        try {
            String url = buildDingTalkUrl(webhook.trim(), secret);
            ObjectNode payload = objectMapper.createObjectNode();
            payload.put("msgtype", "markdown");
            ObjectNode markdownNode = payload.putObject("markdown");
            markdownNode.put("title", title);
            markdownNode.put("text", markdown);

            String responseBody = postJson(url, objectMapper.writeValueAsString(payload));
            JsonNode responseJson = objectMapper.readTree(responseBody);
            int errCode = responseJson.path("errcode").asInt(0);
            if (errCode == 0) {
                return buildResult(PushConfigService.CHANNEL_DINGTALK, displayName, true, "钉钉推送成功");
            }
            String errMsg = responseJson.path("errmsg").asText("未知错误");
            log.warn("钉钉推送失败: errcode={}, errmsg={}", errCode, errMsg);
            return buildResult(PushConfigService.CHANNEL_DINGTALK, displayName, false,
                    "钉钉推送失败: " + errMsg + " (errcode=" + errCode + ")");
        } catch (Exception e) {
            log.warn("钉钉推送异常: {}", e.getMessage());
            return buildResult(PushConfigService.CHANNEL_DINGTALK, displayName, false, "钉钉推送异常: " + e.getMessage());
        }
    }

    public PushChannelResultDto sendFeishu(String webhook, String secret, String title, String markdown) {
        String displayName = "飞书";
        if (webhook == null || webhook.isBlank()) {
            return buildResult(PushConfigService.CHANNEL_FEISHU, displayName, false, "未配置飞书 Webhook 地址");
        }
        try {
            ObjectNode payload = objectMapper.createObjectNode();
            payload.put("msg_type", "interactive");
            ObjectNode card = payload.putObject("card");
            ObjectNode config = card.putObject("config");
            config.put("wide_screen_mode", true);
            ObjectNode header = card.putObject("header");
            header.put("template", "red");
            ObjectNode headerTitle = header.putObject("title");
            headerTitle.put("tag", "plain_text");
            headerTitle.put("content", title);
            ObjectNode elements = card.putArray("elements").addObject();
            elements.put("tag", "markdown");
            elements.put("content", markdown);

            if (secret != null && !secret.isBlank()) {
                String timestamp = String.valueOf(System.currentTimeMillis() / 1000);
                payload.put("timestamp", timestamp);
                payload.put("sign", buildFeishuSign(timestamp, secret.trim()));
            }

            String responseBody = postJson(webhook.trim(), objectMapper.writeValueAsString(payload));
            JsonNode responseJson = objectMapper.readTree(responseBody);
            int code = responseJson.has("code") ? responseJson.path("code").asInt(-1) : responseJson.path("StatusCode").asInt(-1);
            if (code == 0) {
                return buildResult(PushConfigService.CHANNEL_FEISHU, displayName, true, "飞书推送成功");
            }
            String msg = responseJson.has("msg") ? responseJson.path("msg").asText("未知错误")
                    : responseJson.path("StatusMessage").asText("未知错误");
            log.warn("飞书推送失败: code={}, msg={}", code, msg);
            return buildResult(PushConfigService.CHANNEL_FEISHU, displayName, false,
                    "飞书推送失败: " + msg + " (code=" + code + ")");
        } catch (Exception e) {
            log.warn("飞书推送异常: {}", e.getMessage());
            return buildResult(PushConfigService.CHANNEL_FEISHU, displayName, false, "飞书推送异常: " + e.getMessage());
        }
    }

    private String buildDingTalkUrl(String webhook, String secret) throws Exception {
        if (secret == null || secret.isBlank()) {
            return webhook;
        }
        long timestamp = System.currentTimeMillis();
        String stringToSign = timestamp + "\n" + secret.trim();
        Mac mac = Mac.getInstance(HMAC_SHA256);
        mac.init(new SecretKeySpec(secret.trim().getBytes(StandardCharsets.UTF_8), HMAC_SHA256));
        byte[] signData = mac.doFinal(stringToSign.getBytes(StandardCharsets.UTF_8));
        String sign = URLEncoder.encode(Base64.getEncoder().encodeToString(signData), StandardCharsets.UTF_8);
        String separator = webhook.contains("?") ? "&" : "?";
        return webhook + separator + "timestamp=" + timestamp + "&sign=" + sign;
    }

    private String buildFeishuSign(String timestamp, String secret) throws Exception {
        String stringToSign = timestamp + "\n" + secret;
        Mac mac = Mac.getInstance(HMAC_SHA256);
        mac.init(new SecretKeySpec(stringToSign.getBytes(StandardCharsets.UTF_8), HMAC_SHA256));
        byte[] signData = mac.doFinal(new byte[0]);
        return Base64.getEncoder().encodeToString(signData);
    }

    private String postJson(String url, String body) throws IOException {
        Request request = new Request.Builder()
                .url(url)
                .post(RequestBody.create(body, JSON_MEDIA_TYPE))
                .build();
        try (Response response = httpClient.newCall(request).execute()) {
            String responseBody = response.body() != null ? response.body().string() : "";
            if (!response.isSuccessful()) {
                throw new IOException("HTTP " + response.code() + " " + responseBody);
            }
            return responseBody;
        }
    }

    private PushChannelResultDto buildResult(String channel, String displayName, boolean success, String message) {
        return PushChannelResultDto.builder()
                .channel(channel)
                .displayName(displayName)
                .success(success)
                .message(message)
                .build();
    }
}
