export interface SavePushChannelConfigRequest {
  enabled: boolean
  webhook?: string
  secret?: string
  clearSecret?: boolean
}

export interface SavePushConfigRequest {
  enabled: boolean
  pushTime: string
  lotteryTypes: string[]
  includeLlm: boolean
  candidateCount: number
  dingtalk: SavePushChannelConfigRequest
  feishu: SavePushChannelConfigRequest
}
