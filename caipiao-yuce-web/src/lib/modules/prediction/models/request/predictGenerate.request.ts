export interface PredictGenerateRequest {
  lotteryType: string;
  targetIssue?: string;
  includeLlm?: boolean;
  candidateCount?: number;
}
