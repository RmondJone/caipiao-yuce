export interface SavePushRuleRequest {
  id?: number
  name: string
  enabled: boolean
  weekdays: number[]
  pushTime: string
  lotteryTypes: string[]
  includeLlm: boolean
  candidateCount: number
  llmHistoryCount?: number
  channels: string[]
}
