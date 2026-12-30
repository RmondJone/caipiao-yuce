package com.caipiao.brain.llm;

import lombok.Getter;

import java.util.Locale;

@Getter
public enum LlmProvider {

    GLM("GLM", "智谱 GLM", "https://open.bigmodel.cn/api/anthropic", "glm-5.3"),
    DEEPSEEK("DEEPSEEK", "DeepSeek", "https://api.deepseek.com/v1", "deepseek-chat"),
    OPENAI("OPENAI", "OpenAI", "https://api.openai.com/v1", "gpt-4o"),
    CLAUDE("CLAUDE", "Claude", "https://api.anthropic.com", "claude-3-5-sonnet-20241022"),
    MINIMAX("MINIMAX", "MiniMax", "https://api.minimax.cn/anthropic", "MiniMax-M3"),
    KIMI("KIMI", "Kimi (Moonshot)", "https://api.moonshot.cn/v1", "kimi-k3.1-pro"),
    GEMINI("GEMINI", "Google Gemini", "https://generativelanguage.googleapis.com", "gemini-1.5-pro");

    private final String code;
    private final String displayName;
    private final String defaultBaseUrl;
    private final String defaultModel;

    LlmProvider(String code, String displayName, String defaultBaseUrl, String defaultModel) {
        this.code = code;
        this.displayName = displayName;
        this.defaultBaseUrl = defaultBaseUrl;
        this.defaultModel = defaultModel;
    }

    public String getApiKeyConfigKey() {
        return code + "_API_KEY";
    }

    public String getBaseUrlConfigKey() {
        return code + "_BASE_URL";
    }

    public String getModelConfigKey() {
        return code + "_MODEL_NAME";
    }

    public static LlmProvider fromCode(String code) {
        if (code == null || code.isBlank()) {
            return DEEPSEEK;
        }
        String normalized = code.trim().toUpperCase(Locale.ROOT);
        for (LlmProvider provider : values()) {
            if (provider.code.equals(normalized)) {
                return provider;
            }
        }
        return DEEPSEEK;
    }
}
