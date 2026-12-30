import type { LotteryDraw } from './lotteryDraw.response';

export interface DrawPageResponse {
  total: number;
  page: number;
  size: number;
  pages: number;
  list: LotteryDraw[];
}
