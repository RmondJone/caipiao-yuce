export interface SavePushChannelRequest {
  webhook?: string
  secret?: string
  clearSecret?: boolean
}

export interface SavePushChannelConfigRequest {
  dingtalk: SavePushChannelRequest
  feishu: SavePushChannelRequest
}
