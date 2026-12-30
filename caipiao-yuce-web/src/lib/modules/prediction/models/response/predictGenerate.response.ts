import type { NumberStat, PredictionCandidate } from './predictionCommon.response';

export interface NumberCombination {
  frontNumbers: number[];
  backNumbers: number[];
}

export interface LlmPrediction {
  frontNumbers: number[];
  backNumbers: number[];
  confidence: number;
  reasoning: string;
  alternatives: NumberCombination[];
  provider?: string;
  model?: string;
}

export interface PredictGenerateResponse {
  predictionId: number;
  lotteryType: string;
  lotteryTypeName: string;
  targetIssue: string;
  localEngineDesc: string;
  sampleCount: number;
  recommendedFrontNumbers: number[];
  recommendedBackNumbers: number[];
  localCandidates: PredictionCandidate[];
  frontStats: NumberStat[];
  backStats: NumberStat[];
  llmUsed: boolean;
  llmProvider?: string | null;
  llmModel?: string | null;
  llmResult?: LlmPrediction | null;
  llmPrompt?: string | null;
  llmReply?: string | null;
  llmHistoryWarning?: string | null;
  llmError?: string | null;
  disclaimer: string;
  createTime: string;
}
