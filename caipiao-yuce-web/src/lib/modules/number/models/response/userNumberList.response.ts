import type { UserNumberItem } from './userNumber.response';

export interface UserNumberListResponse {
  total: number;
  page: number;
  size: number;
  pages: number;
  list: UserNumberItem[];
}
