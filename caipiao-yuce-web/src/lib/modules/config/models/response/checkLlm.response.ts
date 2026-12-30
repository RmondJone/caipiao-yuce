export interface CheckLlmResponse {
  available: boolean;
  provider: string;
  modelName: string;
  baseUrl: string;
  responseTimeMs: number;
  message: string;
}
