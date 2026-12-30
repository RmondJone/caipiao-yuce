export interface PushChannelConfigItem {
  channel: string
  displayName: string
  enabled: boolean
  webhookConfigured: boolean
  webhookMasked: string
  secretConfigured: boolean
}

export interface PushConfigResponse {
  enabled: boolean
  pushTime: string
  lotteryTypes: string[]
  includeLlm: boolean
  candidateCount: number
  channels: PushChannelConfigItem[]
  lastPushTime: string
  lastPushResult: string
}
