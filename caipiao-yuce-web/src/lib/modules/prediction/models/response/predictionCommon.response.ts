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
}
