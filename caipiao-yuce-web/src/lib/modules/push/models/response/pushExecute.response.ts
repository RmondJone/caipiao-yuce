export interface PushChannelResultItem {
  channel: string
  displayName: string
  success: boolean
  message: string
}

export interface PushLotteryResultItem {
  lotteryType: string
  lotteryTypeName: string
  targetIssue: string
  frontNumbers: number[]
  backNumbers: number[]
  llmUsed: boolean
  success: boolean
  errorMessage: string
  recommendedNumbers?: { frontNumbers: number[]; backNumbers: number[] }[]
}

export interface PushExecuteResultResponse {
  success: boolean
  message: string
  executedAt: string
  lotteryResults: PushLotteryResultItem[]
  channelResults: PushChannelResultItem[]
}
