package com.caipiao.brain.llm;

import com.caipiao.config.dynamic.DynamicConfigService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class LlmClientRouter {

    private static final MediaType JSON_MEDIA_TYPE = MediaType.parse("application/json; charset=utf-8");

    private final DynamicConfigService configService;
    private final ObjectMapper objectMapper;

    private final OkHttpClient httpClient = new OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(90, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build();

    public boolean isLlmEnabled() {
        return "true".equalsIgnoreCase(configService.getConfig("LLM_ENABLED", "false").trim());
    }

    public LlmProvider getActiveProvider() {
        return LlmProvider.fromCode(configService.getConfig("LLM_PROVIDER", "DEEPSEEK"));
    }

    public String resolveApiKey(LlmProvider provider) {
        return trimToEmpty(configService.getConfig(provider.getApiKeyConfigKey(), ""));
    }

    public String resolveBaseUrl(LlmProvider provider) {
        String configured = trimToEmpty(configService.getConfig(provider.getBaseUrlConfigKey(), ""));
        return configured.isEmpty() ? provider.getDefaultBaseUrl() : configured;
    }

    public String resolveModel(LlmProvider provider) {
        String configured = trimToEmpty(configService.getConfig(provider.getModelConfigKey(), ""));
        return configured.isEmpty() ? provider.getDefaultModel() : configured;
    }

    public LlmChatResult chatActive(String systemPrompt, String userPrompt) {
        LlmProvider provider = getActiveProvider();
        return chat(provider, resolveApiKey(provider), resolveBaseUrl(provider), resolveModel(provider), systemPrompt, userPrompt);
    }

    public LlmChatResult chat(
            LlmProvider provider,
            String rawApiKey,
            String rawBaseUrl,
            String rawModel,
            String systemPrompt,
            String userPrompt
    ) {
        long start = System.currentTimeMillis();
        String apiKey = isUsableApiKey(rawApiKey) ? rawApiKey.trim() : resolveApiKey(provider);
        String baseUrl = isBlank(rawBaseUrl) ? resolveBaseUrl(provider) : rawBaseUrl.trim();
        String model = isBlank(rawModel) ? resolveModel(provider) : rawModel.trim();

        if (isBlank(apiKey)) {
            return LlmChatResult.builder()
                    .success(false)
                    .provider(provider.getCode())
                    .model(model)
                    .baseUrl(baseUrl)
                    .elapsedMs(System.currentTimeMillis() - start)
                    .error("未配置 " + provider.getDisplayName() + " 的 API Key")
                    .build();
        }

        try {
            String protocol = resolveProtocol(provider, baseUrl);
            Response response;
            if ("ANTHROPIC".equals(protocol)) {
                response = callAnthropic(baseUrl, apiKey, model, systemPrompt, userPrompt);
            } else if ("GEMINI".equals(protocol)) {
                response = callGemini(baseUrl, apiKey, model, systemPrompt, userPrompt);
            } else {
                response = callOpenAi(baseUrl, apiKey, model, systemPrompt, userPrompt);
            }

            try (response) {
                String body = response.body() != null ? response.body().string() : "";
                if (!response.isSuccessful()) {
                    return LlmChatResult.builder()
                            .success(false)
                            .provider(provider.getCode())
                            .model(model)
                            .baseUrl(baseUrl)
                            .elapsedMs(System.currentTimeMillis() - start)
                            .error("HTTP " + response.code() + ": " + truncate(body, 300))
                            .build();
                }

                String content = extractContent(protocol, body);
                if (isBlank(content)) {
                    return LlmChatResult.builder()
                            .success(false)
                            .provider(provider.getCode())
                            .model(model)
                            .baseUrl(baseUrl)
                            .elapsedMs(System.currentTimeMillis() - start)
                            .error("响应中未提取到有效文本: " + truncate(body, 300))
                            .build();
                }
                return LlmChatResult.builder()
                        .success(true)
                        .content(content.trim())
                        .provider(provider.getCode())
                        .model(model)
                        .baseUrl(baseUrl)
                        .elapsedMs(System.currentTimeMillis() - start)
                        .build();
            }
        } catch (Exception e) {
            log.warn("调用大模型 {} 异常: {}", provider.getCode(), e.getMessage());
            return LlmChatResult.builder()
                    .success(false)
                    .provider(provider.getCode())
                    .model(model)
                    .baseUrl(baseUrl)
                    .elapsedMs(System.currentTimeMillis() - start)
                    .error(e.getMessage() != null ? e.getMessage() : "调用大模型异常")
                    .build();
        }
    }

    private String resolveProtocol(LlmProvider provider, String baseUrl) {
        String lower = baseUrl.toLowerCase(Locale.ROOT);
        if (provider == LlmProvider.CLAUDE || lower.contains("anthropic")) {
            return "ANTHROPIC";
        }
        if (provider == LlmProvider.GEMINI && !lower.contains("openai") && !lower.endsWith("/chat/completions")) {
            return "GEMINI";
        }
        return "OPENAI";
    }

    private Response callOpenAi(String baseUrl, String apiKey, String model, String systemPrompt, String userPrompt) throws Exception {
        String cleanBase = baseUrl.replaceAll("/+$", "");
        String targetUrl = cleanBase.endsWith("/chat/completions") ? cleanBase : cleanBase + "/chat/completions";
        String jsonBody = objectMapper.writeValueAsString(java.util.Map.of(
                "model", model,
                "messages", List.of(
                        java.util.Map.of("role", "system", "content", systemPrompt),
                        java.util.Map.of("role", "user", "content", userPrompt)
                ),
                "temperature", 0.3
        ));
        Request request = new Request.Builder()
                .url(targetUrl)
                .addHeader("Authorization", "Bearer " + apiKey)
                .post(RequestBody.create(jsonBody, JSON_MEDIA_TYPE))
                .build();
        return httpClient.newCall(request).execute();
    }

    private Response callAnthropic(String baseUrl, String apiKey, String model, String systemPrompt, String userPrompt) throws Exception {
        String cleanBase = baseUrl.replaceAll("/+$", "");
        String targetUrl;
        if (cleanBase.endsWith("/v1/messages")) {
            targetUrl = cleanBase;
        } else if (cleanBase.endsWith("/v1")) {
            targetUrl = cleanBase + "/messages";
        } else {
            targetUrl = cleanBase + "/v1/messages";
        }
        String jsonBody = objectMapper.writeValueAsString(java.util.Map.of(
                "model", model,
                "max_tokens", 2000,
                "temperature", 0.3,
                "system", systemPrompt,
                "messages", List.of(java.util.Map.of("role", "user", "content", userPrompt))
        ));
        Request request = new Request.Builder()
                .url(targetUrl)
                .addHeader("x-api-key", apiKey)
                .addHeader("anthropic-version", "2023-06-01")
                .post(RequestBody.create(jsonBody, JSON_MEDIA_TYPE))
                .build();
        return httpClient.newCall(request).execute();
    }

    private Response callGemini(String baseUrl, String apiKey, String model, String systemPrompt, String userPrompt) throws Exception {
        String cleanBase = baseUrl.replaceAll("/+$", "");
        String prefix = cleanBase.endsWith("/v1beta") ? cleanBase : cleanBase + "/v1beta";
        String targetUrl = prefix + "/models/" + model + ":generateContent?key=" + apiKey;
        String jsonBody = objectMapper.writeValueAsString(java.util.Map.of(
                "system_instruction", java.util.Map.of("parts", List.of(java.util.Map.of("text", systemPrompt))),
                "contents", List.of(java.util.Map.of(
                        "role", "user",
                        "parts", List.of(java.util.Map.of("text", userPrompt))
                )),
                "generationConfig", java.util.Map.of("temperature", 0.3, "maxOutputTokens", 2000)
        ));
        Request request = new Request.Builder()
                .url(targetUrl)
                .post(RequestBody.create(jsonBody, JSON_MEDIA_TYPE))
                .build();
        return httpClient.newCall(request).execute();
    }

    private String extractContent(String protocol, String body) throws Exception {
        JsonNode root = objectMapper.readTree(body);
        if ("ANTHROPIC".equals(protocol)) {
            StringBuilder sb = new StringBuilder();
            JsonNode content = root.path("content");
            if (content.isArray()) {
                for (JsonNode block : content) {
                    String text = block.path("text").asText("");
                    if (!text.isEmpty()) {
                        sb.append(text);
                    }
                }
            }
            return sb.toString();
        }
        if ("GEMINI".equals(protocol)) {
            JsonNode candidates = root.path("candidates");
            if (candidates.isArray() && !candidates.isEmpty()) {
                JsonNode parts = candidates.get(0).path("content").path("parts");
                StringBuilder sb = new StringBuilder();
                if (parts.isArray()) {
                    for (JsonNode part : parts) {
                        String text = part.path("text").asText("");
                        if (!text.isEmpty()) {
                            sb.append(text);
                        }
                    }
                }
                return sb.toString();
            }
            return "";
        }
        JsonNode choices = root.path("choices");
        if (choices.isArray() && !choices.isEmpty()) {
            JsonNode message = choices.get(0).path("message");
            String content = message.path("content").asText("");
            if (isBlank(content)) {
                content = message.path("reasoning_content").asText("");
            }
            return content;
        }
        return "";
    }

    private boolean isUsableApiKey(String apiKey) {
        return !isBlank(apiKey) && !apiKey.contains("*");
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private String trimToEmpty(String value) {
        return value == null ? "" : value.trim();
    }

    private String truncate(String value, int maxLen) {
        if (value == null) {
            return "";
        }
        return value.length() <= maxLen ? value : value.substring(0, maxLen) + "...";
    }
}
