export interface LotterySyncResultItem {
  lotteryType: string;
  success: boolean;
  fetched: number;
  inserted: number;
  updated: number;
  pagesScanned: number;
  message: string;
}

export interface LotterySyncResponse {
  results: LotterySyncResultItem[];
}
