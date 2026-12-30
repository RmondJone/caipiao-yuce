export interface MatchDistributionItem {
  label: string;
  frontMatch: number;
  backMatch: number;
  count: number;
}

export interface MatchRecordItem {
  issue: string;
  drawDate?: string | null;
  drawFrontNumbers: number[];
  drawBackNumbers: number[];
  matchedFrontNumbers: number[];
  matchedBackNumbers: number[];
  matchedFrontCount: number;
  matchedBackCount: number;
  prizeLevel: string;
  won: boolean;
}

export interface MatchHistoryResponse {
  lotteryType: string;
  lotteryTypeName: string;
  frontNumbers: number[];
  backNumbers: number[];
  totalDraws: number;
  scopeDraws: number;
  anyMatchCount: number;
  matchedCount: number;
  maxFrontMatch: number;
  maxBackMatch: number;
  distribution: MatchDistributionItem[];
  records: MatchRecordItem[];
}
