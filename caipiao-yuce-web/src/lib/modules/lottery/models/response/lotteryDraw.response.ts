export interface PrizeGrade {
  level: string;
  count: string;
  amount: string;
}

export interface LotteryDraw {
  id: number;
  lotteryType: string;
  lotteryTypeName: string;
  issue: string;
  drawDate?: string | null;
  frontNumbers: number[];
  backNumbers: number[];
  sales?: string | null;
  poolMoney?: string | null;
  prizeDetail: PrizeGrade[];
  source?: string | null;
  updateTime?: string | null;
}
