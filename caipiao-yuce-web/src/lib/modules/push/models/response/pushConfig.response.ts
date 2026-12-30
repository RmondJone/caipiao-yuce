export interface PushChannelConfigItem {
  channel: string
  displayName: string
  webhookConfigured: boolean
  webhookMasked: string
  secretConfigured: boolean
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
  channels: string[]
  lastPushTime: string
  lastPushResult: string
}

export interface PushConfigResponse {
  channels: PushChannelConfigItem[]
  rules: PushRuleItem[]
}
