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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class LlmClientRouter {

    private static final MediaType JSON_MEDIA_TYPE = MediaType.parse("application/json; charset=utf-8");
    private static final String THINKING_EFFORT_CONFIG_KEY = "LLM_THINKING_EFFORT";
    private static final String DEFAULT_THINKING_EFFORT = "low";
    private static final Set<String> ALLOWED_THINKING_EFFORTS = Set.of("low", "medium", "high");

    private final DynamicConfigService configService;
    private final ObjectMapper objectMapper;

    private final OkHttpClient httpClient = new OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(180, TimeUnit.SECONDS)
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

    // 注释：读取大模型思考强度配置，非法值回退为默认 low
    // 时间：2026/12/30 17:45
    public String getThinkingEffort() {
        String configured = trimToEmpty(configService.getConfig(THINKING_EFFORT_CONFIG_KEY, DEFAULT_THINKING_EFFORT))
                .toLowerCase(Locale.ROOT);
        return ALLOWED_THINKING_EFFORTS.contains(configured) ? configured : DEFAULT_THINKING_EFFORT;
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
            int maxTokens = resolveMaxTokens(provider);
            String thinkingEffort = getThinkingEffort();
            Response response;
            if ("ANTHROPIC".equals(protocol)) {
                response = callAnthropic(baseUrl, apiKey, model, systemPrompt, userPrompt, maxTokens, provider, thinkingEffort);
            } else if ("GEMINI".equals(protocol)) {
                response = callGemini(baseUrl, apiKey, model, systemPrompt, userPrompt, maxTokens, thinkingEffort);
            } else {
                response = callOpenAi(baseUrl, apiKey, model, systemPrompt, userPrompt, provider, thinkingEffort);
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

                String stopReason = extractStopReason(protocol, body);
                String content = extractContent(protocol, body);
                if (isBlank(content)) {
                    String reasonText = isBlank(stopReason) ? "" : "（stop_reason=" + stopReason + "，可能输出被截断或只返回了思考过程）";
                    log.warn("大模型 {} 响应未提取到有效文本: stop_reason={}, body={}",
                            provider.getCode(), stopReason, truncate(body, 500));
                    return LlmChatResult.builder()
                            .success(false)
                            .provider(provider.getCode())
                            .model(model)
                            .baseUrl(baseUrl)
                            .elapsedMs(System.currentTimeMillis() - start)
                            .stopReason(stopReason)
                            .error("响应中未提取到有效文本" + reasonText + ": " + truncate(body, 300))
                            .build();
                }
                return LlmChatResult.builder()
                        .success(true)
                        .content(content.trim())
                        .provider(provider.getCode())
                        .model(model)
                        .baseUrl(baseUrl)
                        .elapsedMs(System.currentTimeMillis() - start)
                        .stopReason(stopReason)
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

    private Response callOpenAi(
            String baseUrl,
            String apiKey,
            String model,
            String systemPrompt,
            String userPrompt,
            LlmProvider provider,
            String thinkingEffort
    ) throws Exception {
        String cleanBase = baseUrl.replaceAll("/+$", "");
        String targetUrl = cleanBase.endsWith("/chat/completions") ? cleanBase : cleanBase + "/chat/completions";
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", model);
        body.put("messages", List.of(
                Map.of("role", "system", "content", systemPrompt),
                Map.of("role", "user", "content", userPrompt)
        ));
        body.put("temperature", 0.3);
        if (supportsOpenAiReasoning(provider, model)) {
            body.put("reasoning_effort", thinkingEffort);
        }
        String jsonBody = objectMapper.writeValueAsString(body);
        Request request = new Request.Builder()
                .url(targetUrl)
                .addHeader("Authorization", "Bearer " + apiKey)
                .post(RequestBody.create(jsonBody, JSON_MEDIA_TYPE))
                .build();
        return httpClient.newCall(request).execute();
    }

    private Response callAnthropic(
            String baseUrl,
            String apiKey,
            String model,
            String systemPrompt,
            String userPrompt,
            int maxTokens,
            LlmProvider provider,
            String thinkingEffort
    ) throws Exception {
        String cleanBase = baseUrl.replaceAll("/+$", "");
        String targetUrl;
        if (cleanBase.endsWith("/v1/messages")) {
            targetUrl = cleanBase;
        } else if (cleanBase.endsWith("/v1")) {
            targetUrl = cleanBase + "/messages";
        } else {
            targetUrl = cleanBase + "/v1/messages";
        }
        int effectiveMaxTokens = maxTokens;
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", model);
        body.put("max_tokens", effectiveMaxTokens);
        body.put("temperature", 0.3);
        body.put("system", systemPrompt);
        body.put("messages", List.of(Map.of("role", "user", "content", userPrompt)));

        if (provider == LlmProvider.MINIMAX) {
            // MiniMax 使用 Anthropic 兼容协议的 output_config.effort
            body.put("output_config", Map.of("effort", thinkingEffort));
        } else if (provider == LlmProvider.CLAUDE && supportsClaudeThinking(model)) {
            // Claude 扩展思考通过 thinking.budget_tokens 控制，且要求 temperature=1、max_tokens > budget_tokens
            int budgetTokens = claudeThinkingBudget(thinkingEffort);
            effectiveMaxTokens = Math.max(effectiveMaxTokens, budgetTokens + 4096);
            body.put("max_tokens", effectiveMaxTokens);
            body.put("temperature", 1);
            body.put("thinking", Map.of("type", "enabled", "budget_tokens", budgetTokens));
        } else if (provider == LlmProvider.GLM && supportsGlmThinking(model)) {
            // GLM 仅支持开关思考，low 映射为关闭思考，medium/high 映射为开启思考
            body.put("thinking", Map.of("type", "low".equals(thinkingEffort) ? "disabled" : "enabled"));
        }

        String jsonBody = objectMapper.writeValueAsString(body);
        Request request = new Request.Builder()
                .url(targetUrl)
                .addHeader("x-api-key", apiKey)
                .addHeader("anthropic-version", "2023-06-01")
                .post(RequestBody.create(jsonBody, JSON_MEDIA_TYPE))
                .build();
        return httpClient.newCall(request).execute();
    }

    private Response callGemini(
            String baseUrl,
            String apiKey,
            String model,
            String systemPrompt,
            String userPrompt,
            int maxTokens,
            String thinkingEffort
    ) throws Exception {
        String cleanBase = baseUrl.replaceAll("/+$", "");
        String prefix = cleanBase.endsWith("/v1beta") ? cleanBase : cleanBase + "/v1beta";
        String targetUrl = prefix + "/models/" + model + ":generateContent?key=" + apiKey;
        int effectiveMaxTokens = maxTokens;
        Map<String, Object> generationConfig = new LinkedHashMap<>();
        generationConfig.put("temperature", 0.3);
        if (supportsGeminiThinking(model)) {
            if (isGemini3Model(model)) {
                generationConfig.put("thinkingConfig", Map.of("thinkingLevel", thinkingEffort));
            } else {
                generationConfig.put("thinkingConfig", Map.of("thinkingBudget", geminiThinkingBudget(thinkingEffort)));
            }
            effectiveMaxTokens = Math.max(effectiveMaxTokens, 32768);
        }
        generationConfig.put("maxOutputTokens", effectiveMaxTokens);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("system_instruction", Map.of("parts", List.of(Map.of("text", systemPrompt))));
        body.put("contents", List.of(Map.of(
                "role", "user",
                "parts", List.of(Map.of("text", userPrompt))
        )));
        body.put("generationConfig", generationConfig);
        String jsonBody = objectMapper.writeValueAsString(body);
        Request request = new Request.Builder()
                .url(targetUrl)
                .post(RequestBody.create(jsonBody, JSON_MEDIA_TYPE))
                .build();
        return httpClient.newCall(request).execute();
    }

    // 注释：仅对支持 OpenAI reasoning_effort 参数的推理模型下发思考强度
    // 时间：2026/12/30 17:55
    private boolean supportsOpenAiReasoning(LlmProvider provider, String model) {
        String lower = model == null ? "" : model.toLowerCase(Locale.ROOT);
        return switch (provider) {
            case OPENAI -> lower.contains("o1") || lower.contains("o3") || lower.contains("o4") || lower.contains("gpt-5");
            case DEEPSEEK -> lower.contains("reasoner") || lower.contains("r1") || lower.contains("thinking");
            case KIMI -> lower.contains("thinking") || lower.contains("k2");
            default -> false;
        };
    }

    private boolean supportsClaudeThinking(String model) {
        String lower = model == null ? "" : model.toLowerCase(Locale.ROOT);
        return lower.contains("claude-3-7") || lower.contains("claude-3.7")
                || lower.contains("claude-4") || lower.contains("claude-5")
                || lower.contains("claude-opus-4") || lower.contains("claude-sonnet-4");
    }

    private int claudeThinkingBudget(String thinkingEffort) {
        return switch (thinkingEffort) {
            case "high" -> 8192;
            case "medium" -> 4096;
            default -> 1024;
        };
    }

    private boolean supportsGlmThinking(String model) {
        String lower = model == null ? "" : model.toLowerCase(Locale.ROOT);
        return lower.contains("glm-4") || lower.contains("glm-5");
    }

    private boolean supportsGeminiThinking(String model) {
        String lower = model == null ? "" : model.toLowerCase(Locale.ROOT);
        return lower.contains("gemini-2.5") || lower.contains("gemini-3");
    }

    private boolean isGemini3Model(String model) {
        String lower = model == null ? "" : model.toLowerCase(Locale.ROOT);
        return lower.contains("gemini-3");
    }

    private int geminiThinkingBudget(String thinkingEffort) {
        return switch (thinkingEffort) {
            case "high" -> 24576;
            case "medium" -> 8192;
            default -> 1024;
        };
    }

    // 注释：按厂商返回合适的最大输出 token 数，深度思考模型需要更大空间以免 JSON 被截断
    // 时间：2026/12/30 17:30
    private int resolveMaxTokens(LlmProvider provider) {
        if (provider == LlmProvider.MINIMAX) {
            return 16384;
        }
        return 8192;
    }

    private String extractContent(String protocol, String body) throws Exception {
        JsonNode root = objectMapper.readTree(body);
        if ("ANTHROPIC".equals(protocol)) {
            StringBuilder sb = new StringBuilder();
            JsonNode content = root.path("content");
            if (content.isArray()) {
                for (JsonNode block : content) {
                    String blockType = block.path("type").asText("");
                    if ("thinking".equals(blockType) || "redacted_thinking".equals(blockType)) {
                        continue;
                    }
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
                        boolean thought = part.path("thought").asBoolean(false);
                        if (thought) {
                            continue;
                        }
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
            return message.path("content").asText("");
        }
        return "";
    }

    // 注释：提取响应中的结束原因，便于定位输出截断问题
    // 时间：2026/12/30 19:00
    private String extractStopReason(String protocol, String body) {
        try {
            JsonNode root = objectMapper.readTree(body);
            if ("ANTHROPIC".equals(protocol)) {
                return root.path("stop_reason").asText("");
            }
            if ("GEMINI".equals(protocol)) {
                JsonNode candidates = root.path("candidates");
                if (candidates.isArray() && !candidates.isEmpty()) {
                    return candidates.get(0).path("finishReason").asText("");
                }
                return "";
            }
            JsonNode choices = root.path("choices");
            if (choices.isArray() && !choices.isEmpty()) {
                return choices.get(0).path("finish_reason").asText("");
            }
            return "";
        } catch (Exception e) {
            return "";
        }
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
