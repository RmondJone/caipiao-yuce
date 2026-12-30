import type { PredictionCandidate } from './predictionCommon.response';

export interface PredictionRecordItem {
  id: number;
  lotteryType: string;
  lotteryTypeName: string;
  targetIssue?: string | null;
  frontNumbers: number[];
  backNumbers: number[];
  llmUsed: boolean;
  llmProvider?: string | null;
  llmModel?: string | null;
  llmConfidence?: number | null;
  llmReasoning?: string | null;
  localCandidates: PredictionCandidate[];
  createTime?: string | null;
}

export interface PredictionHistoryResponse {
  total: number;
  page: number;
  size: number;
  pages: number;
  list: PredictionRecordItem[];
}
