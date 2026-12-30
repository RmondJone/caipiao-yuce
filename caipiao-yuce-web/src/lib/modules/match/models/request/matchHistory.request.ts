export interface MatchHistoryRequest {
  lotteryType: string;
  frontNumbers: number[];
  backNumbers: number[];
  lastN?: number;
  minFrontMatch?: number;
  minBackMatch?: number;
}
