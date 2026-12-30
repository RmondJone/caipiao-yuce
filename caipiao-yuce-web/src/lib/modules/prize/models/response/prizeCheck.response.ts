import type { PrizeGrade } from '../../../lottery/models/response/lotteryDraw.response';

export interface PrizeCheckResponse {
  lotteryType: string;
  lotteryTypeName: string;
  issue: string;
  drawDate?: string | null;
  userFrontNumbers: number[];
  userBackNumbers: number[];
  drawFrontNumbers: number[];
  drawBackNumbers: number[];
  matchedFrontNumbers: number[];
  matchedBackNumbers: number[];
  matchedFrontCount: number;
  matchedBackCount: number;
  won: boolean;
  prizeLevel: string;
  prizeRule: string;
  prizeDetail: PrizeGrade[];
  checkedAt: string;
}
