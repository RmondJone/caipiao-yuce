export interface SaveUserNumberRequest {
  lotteryType: string;
  issue?: string;
  frontNumbers: number[];
  backNumbers: number[];
  note?: string;
}
