export interface NumberStat {
  number: number;
  frequency: number;
  omission: number;
  level: string;
}

export interface PredictionCandidate {
  strategy: string;
  strategyName: string;
  frontNumbers: number[];
  backNumbers: number[];
  score: number;
  explanation: string;
  drawn?: boolean | null;
  won?: boolean | null;
  prizeLevel?: string | null;
  prizeRule?: string | null;
  matchedFrontNumbers?: number[] | null;
  matchedBackNumbers?: number[] | null;
  matchedFrontCount?: number | null;
  matchedBackCount?: number | null;
}
