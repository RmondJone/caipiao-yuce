export interface UserNumberItem {
  id: number;
  lotteryType: string;
  lotteryTypeName: string;
  issue?: string | null;
  frontNumbers: number[];
  backNumbers: number[];
  note?: string | null;
  createTime?: string | null;
  lastCheckedIssue?: string | null;
  won?: boolean;
  prizeLevel?: string | null;
  winCheckedTime?: string | null;
}
