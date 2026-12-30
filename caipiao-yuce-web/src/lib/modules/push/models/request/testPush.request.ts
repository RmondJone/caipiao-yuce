export interface TestPushRequest {
  channel: 'DINGTALK' | 'FEISHU'
  webhook?: string
  secret?: string
}
