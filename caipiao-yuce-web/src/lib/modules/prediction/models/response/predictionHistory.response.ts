import type { PredictionCandidate } from './predictionCommon.response';
import type { NumberCombination } from './predictGenerate.response';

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
  llmPrompt?: string | null;
  llmReply?: string | null;
  llmRequestPrompt?: string | null;
  llmAlternatives?: NumberCombination[] | null;
  llmError?: string | null;
  localCandidates: PredictionCandidate[];
  drawn?: boolean;
  won?: boolean;
  prizeLevel?: string | null;
  prizeRule?: string | null;
  drawDate?: string | null;
  drawFrontNumbers?: number[] | null;
  drawBackNumbers?: number[] | null;
  matchedFrontNumbers?: number[] | null;
  matchedBackNumbers?: number[] | null;
  matchedFrontCount?: number | null;
  matchedBackCount?: number | null;
  createTime?: string | null;
}

export interface PredictionHistoryResponse {
  total: number;
  page: number;
  size: number;
  pages: number;
  list: PredictionRecordItem[];
}
