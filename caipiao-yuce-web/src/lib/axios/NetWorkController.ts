import { get, post } from './axios';
import { ApiResponse } from './types';

import type { AuthSetupRequest } from '../modules/auth/models/request/authSetup.request';
import type { AuthLoginRequest, Auth2FaVerifyRequest } from '../modules/auth/models/request/authLogin.request';
import type { AuthLogoutRequest, AuthRefreshRequest } from '../modules/auth/models/request/authSession.request';
import type { UpdatePasswordRequest } from '../modules/auth/models/request/updatePassword.request';
import type {
  Auth2FaDisableRequest,
  Auth2FaEnableRequest,
  Auth2FaSetupRequest,
} from '../modules/auth/models/request/auth2fa.request';
import type { AuthStatusResponse } from '../modules/auth/models/response/authStatus.response';
import type { AuthLoginResponse, AuthTokenResponse } from '../modules/auth/models/response/authToken.response';
import type { AuthProfileResponse, TotpSetupResponse } from '../modules/auth/models/response/authProfile.response';

import type { CheckLlmRequest } from '../modules/config/models/request/checkLlm.request';
import type { SaveSystemConfigRequest } from '../modules/config/models/request/saveSystemConfig.request';
import type { CheckLlmResponse } from '../modules/config/models/response/checkLlm.response';
import type { LlmProvidersResponse } from '../modules/config/models/response/llmProviders.response';

import type { DrawPageRequest } from '../modules/lottery/models/request/drawPage.request';
import type { LotterySyncRequest } from '../modules/lottery/models/request/lotterySync.request';
import type { LotteryTypeMeta } from '../modules/lottery/models/response/lotteryType.response';
import type { LotteryDraw } from '../modules/lottery/models/response/lotteryDraw.response';
import type { DrawPageResponse } from '../modules/lottery/models/response/drawPage.response';
import type { LotterySyncResponse } from '../modules/lottery/models/response/lotterySync.response';

import type { PredictGenerateRequest } from '../modules/prediction/models/request/predictGenerate.request';
import type { PredictionHistoryRequest } from '../modules/prediction/models/request/predictionHistory.request';
import type { PredictionHistoryDetailRequest } from '../modules/prediction/models/request/predictionHistoryDetail.request';
import type { PredictionHistoryClearRequest } from '../modules/prediction/models/request/predictionHistoryClear.request';
import type { PredictGenerateResponse } from '../modules/prediction/models/response/predictGenerate.response';
import type { PredictionHistoryResponse, PredictionRecordItem } from '../modules/prediction/models/response/predictionHistory.response';

import type { PrizeCheckRequest } from '../modules/prize/models/request/prizeCheck.request';
import type { PrizeCheckResponse } from '../modules/prize/models/response/prizeCheck.response';

import type { MatchHistoryRequest } from '../modules/match/models/request/matchHistory.request';
import type { MatchHistoryResponse } from '../modules/match/models/response/matchHistory.response';

import type { SaveUserNumberRequest } from '../modules/number/models/request/saveUserNumber.request';
import type { UserNumberListRequest } from '../modules/number/models/request/userNumberList.request';
import type { DeleteUserNumberRequest } from '../modules/number/models/request/deleteUserNumber.request';
import type { UserNumberItem } from '../modules/number/models/response/userNumber.response';
import type { UserNumberListResponse } from '../modules/number/models/response/userNumberList.response';

import type { SavePushChannelConfigRequest } from '../modules/push/models/request/savePushChannelConfig.request';
import type { SavePushRuleRequest } from '../modules/push/models/request/savePushRule.request';
import type { DeletePushRuleRequest } from '../modules/push/models/request/deletePushRule.request';
import type { TestPushRequest } from '../modules/push/models/request/testPush.request';
import type { ExecutePushRequest } from '../modules/push/models/request/executePush.request';
import type { PushConfigResponse } from '../modules/push/models/response/pushConfig.response';
import type { PushTestResultResponse } from '../modules/push/models/response/pushTest.response';
import type { PushExecuteResultResponse } from '../modules/push/models/response/pushExecute.response';

export class NetWorkController {

  /// 注释：查询系统初始化状态与当前登录态
  static async getAuthStatus(): Promise<ApiResponse<AuthStatusResponse>> {
    return get<AuthStatusResponse>('/api/auth/status');
  }

  /// 注释：首次进入强制初始化管理员用户名与密码
  static async setupInitialAuth(request: AuthSetupRequest): Promise<ApiResponse<AuthTokenResponse>> {
    return post<AuthTokenResponse>('/api/auth/setup', request);
  }

  /// 注释：管理员账号密码登录
  static async login(request: AuthLoginRequest): Promise<ApiResponse<AuthLoginResponse>> {
    return post<AuthLoginResponse>('/api/auth/login', request);
  }

  /// 注释：登录二次 2FA 动态码校验
  static async verifyLogin2Fa(request: Auth2FaVerifyRequest): Promise<ApiResponse<AuthTokenResponse>> {
    return post<AuthTokenResponse>('/api/auth/login/2fa', request);
  }

  /// 注释：使用 Refresh Token 滑动续签双令牌
  static async refreshAuthToken(request: AuthRefreshRequest): Promise<ApiResponse<AuthTokenResponse>> {
    return post<AuthTokenResponse>('/api/auth/refresh', request);
  }

  /// 注释：退出登录并吊销会话
  static async logout(request: AuthLogoutRequest): Promise<ApiResponse<void>> {
    return post<void>('/api/auth/logout', request);
  }

  /// 注释：获取当前管理员账户安全资料
  static async getAuthProfile(): Promise<ApiResponse<AuthProfileResponse>> {
    return get<AuthProfileResponse>('/api/auth/profile');
  }

  /// 注释：修改用户名与登录密码
  static async updatePassword(request: UpdatePasswordRequest): Promise<ApiResponse<AuthTokenResponse>> {
    return post<AuthTokenResponse>('/api/auth/password/update', request);
  }

  /// 注释：发起 2FA 绑定并生成密钥与二维码 URI
  static async setup2Fa(request: Auth2FaSetupRequest): Promise<ApiResponse<TotpSetupResponse>> {
    return post<TotpSetupResponse>('/api/auth/2fa/setup', request);
  }

  /// 注释：校验 6 位动态码并正式开启 2FA
  static async enable2Fa(request: Auth2FaEnableRequest): Promise<ApiResponse<void>> {
    return post<void>('/api/auth/2fa/enable', request);
  }

  /// 注释：验证密码与动态码后关闭 2FA
  static async disable2Fa(request: Auth2FaDisableRequest): Promise<ApiResponse<void>> {
    return post<void>('/api/auth/2fa/disable', request);
  }

  /// 注释：获取大模型厂商接入配置总览
  static async getLlmProviders(): Promise<ApiResponse<LlmProvidersResponse>> {
    return get<LlmProvidersResponse>('/api/config/llm-providers');
  }

  /// 注释：保存或更新单项系统配置
  static async saveSystemConfig(request: SaveSystemConfigRequest): Promise<ApiResponse<void>> {
    return post<void>('/api/config/save', request);
  }

  /// 注释：检测大模型连通性
  static async checkLlm(request: CheckLlmRequest): Promise<ApiResponse<CheckLlmResponse>> {
    return post<CheckLlmResponse>('/api/config/check-llm', request, { timeout: 95000 });
  }

  /// 注释：获取支持的彩种与规则元数据
  static async getLotteryTypes(): Promise<ApiResponse<LotteryTypeMeta[]>> {
    return get<LotteryTypeMeta[]>('/api/lottery/types');
  }

  /// 注释：手动同步开奖数据
  static async syncLottery(request?: LotterySyncRequest): Promise<ApiResponse<LotterySyncResponse>> {
    return post<LotterySyncResponse>('/api/lottery/sync', request || {}, { timeout: 120000 });
  }

  /// 注释：分页查询历史开奖记录
  static async getDrawPage(request: DrawPageRequest): Promise<ApiResponse<DrawPageResponse>> {
    return post<DrawPageResponse>('/api/lottery/draws', request);
  }

  /// 注释：查询最新一期开奖结果
  static async getLatestDraw(lotteryType: string): Promise<ApiResponse<LotteryDraw>> {
    return get<LotteryDraw>('/api/lottery/latest', { params: { lotteryType } });
  }

  /// 注释：按期号查询开奖结果
  static async getDrawByIssue(lotteryType: string, issue: string): Promise<ApiResponse<LotteryDraw>> {
    return get<LotteryDraw>('/api/lottery/issue', { params: { lotteryType, issue } });
  }

  /// 注释：生成下期号码预测
  static async generatePrediction(request: PredictGenerateRequest): Promise<ApiResponse<PredictGenerateResponse>> {
    return post<PredictGenerateResponse>('/api/predict/generate', request, { timeout: 200000 });
  }

  /// 注释：查询预测历史
  static async getPredictionHistory(request: PredictionHistoryRequest): Promise<ApiResponse<PredictionHistoryResponse>> {
    return post<PredictionHistoryResponse>('/api/predict/history', request);
  }

  /// 注释：查询单条预测历史详情（含完整 LLM 提示词与备选组合）
  static async getPredictionDetail(request: PredictionHistoryDetailRequest): Promise<ApiResponse<PredictionRecordItem>> {
    return post<PredictionRecordItem>('/api/predict/history/detail', request);
  }

  /// 注释：一键清空预测历史
  static async clearPredictionHistory(request?: PredictionHistoryClearRequest): Promise<ApiResponse<void>> {
    return post<void>('/api/predict/history/clear', request || {});
  }

  /// 注释：查询是否中奖
  static async checkPrize(request: PrizeCheckRequest): Promise<ApiResponse<PrizeCheckResponse>> {
    return post<PrizeCheckResponse>('/api/prize/check', request);
  }

  /// 注释：号码与历史开奖匹配统计
  static async matchHistory(request: MatchHistoryRequest): Promise<ApiResponse<MatchHistoryResponse>> {
    return post<MatchHistoryResponse>('/api/match/history', request);
  }

  /// 注释：保存常用号码
  static async saveUserNumber(request: SaveUserNumberRequest): Promise<ApiResponse<UserNumberItem>> {
    return post<UserNumberItem>('/api/number/save', request);
  }

  /// 注释：查询我的号码簿
  static async listUserNumbers(request: UserNumberListRequest): Promise<ApiResponse<UserNumberListResponse>> {
    return post<UserNumberListResponse>('/api/number/list', request);
  }

  /// 注释：删除号码簿记录
  static async deleteUserNumber(request: DeleteUserNumberRequest): Promise<ApiResponse<void>> {
    return post<void>('/api/number/delete', request);
  }

  /// 注释：查询推送渠道配置与定时推送规则列表
  static async getPushConfig(): Promise<ApiResponse<PushConfigResponse>> {
    return get<PushConfigResponse>('/api/push/config');
  }

  /// 注释：保存推送渠道配置 (钉钉 / 飞书)
  static async savePushChannelConfig(request: SavePushChannelConfigRequest): Promise<ApiResponse<void>> {
    return post<void>('/api/push/channel/save', request);
  }

  /// 注释：新增或编辑定时预测推送规则
  static async savePushRule(request: SavePushRuleRequest): Promise<ApiResponse<void>> {
    return post<void>('/api/push/rule/save', request);
  }

  /// 注释：删除定时预测推送规则
  static async deletePushRule(request: DeletePushRuleRequest): Promise<ApiResponse<void>> {
    return post<void>('/api/push/rule/delete', request);
  }

  /// 注释：发送推送测试消息
  static async testPush(request: TestPushRequest): Promise<ApiResponse<PushTestResultResponse>> {
    return post<PushTestResultResponse>('/api/push/test', request, { timeout: 30000 });
  }

  /// 注释：立即执行指定推送规则
  static async executePush(request: ExecutePushRequest): Promise<ApiResponse<PushExecuteResultResponse>> {
    return post<PushExecuteResultResponse>('/api/push/execute', request, { timeout: 420000 });
  }
}
