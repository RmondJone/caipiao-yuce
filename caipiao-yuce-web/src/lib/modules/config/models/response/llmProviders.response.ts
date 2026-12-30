export interface LlmProviderItem {
  provider: string;
  displayName: string;
  apiKeyConfigKey: string;
  baseUrlConfigKey: string;
  modelConfigKey: string;
  apiKeyMasked: string;
  apiKeyConfigured: boolean;
  baseUrl: string;
  modelName: string;
  defaultBaseUrl: string;
  defaultModel: string;
}

export interface LlmProvidersResponse {
  llmEnabled: boolean;
  activeProvider: string;
  thinkingEffort?: string | null;
  providers: LlmProviderItem[];
}
