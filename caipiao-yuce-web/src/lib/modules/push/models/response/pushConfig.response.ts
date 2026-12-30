export interface PushChannelConfigItem {
  channel: string
  displayName: string
  webhookConfigured: boolean
  webhookMasked: string
  webhook: string
  secretConfigured: boolean
  secret: string
}

export interface PushRuleItem {
  id: number
  name: string
  enabled: boolean
  weekdays: number[]
  pushTime: string
  lotteryTypes: string[]
  includeLlm: boolean
  candidateCount: number
  llmHistoryCount?: number | null
  channels: string[]
  lastPushTime: string
  lastPushResult: string
}

export interface PushConfigResponse {
  channels: PushChannelConfigItem[]
  rules: PushRuleItem[]
}
