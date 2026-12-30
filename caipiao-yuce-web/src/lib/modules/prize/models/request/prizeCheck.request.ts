export interface PrizeCheckRequest {
  lotteryType: string;
  issue?: string;
  frontNumbers: number[];
  backNumbers: number[];
}
