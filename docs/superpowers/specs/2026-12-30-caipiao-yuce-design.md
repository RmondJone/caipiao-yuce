# 彩预测（caipiao-yuce）设计说明

日期：2026-12-30
作者：郭翰林

## 1. 目标

在 `/Users/guohanlin/Documents/caipiao-yuce` 下新建一个可独立运行的全栈彩票分析与预测系统，支持双色球（SSQ）和大乐透（DLT）：

1. 自动在线抓取历史与当期开奖数据。
2. 预测下期开奖号码：本地统计引擎（冷热号、遗漏、奇偶/大小均衡）+ 用户自由接入的 LLM 融合分析。
3. 查询指定期号（缺省最新一期）是否中奖，按官方奖级规则判定。
4. 将输入号码与往期历史逐期比对，统计各命中组合（如 5+1、4+0）的期数分布与明细。
5. 完整的用户登录体系（首次初始化管理员、JWT 双令牌、Redis 会话、滑动续签、TOTP 2FA、登录限流、改密、全局登出），实现参照 bit_mq。
6. 大模型接入参照 bit_mq 的动态配置中心与多厂商客户端，支持用户自主配置并测试连通性。

> 免责声明：彩票开奖为独立随机事件，本系统所有预测仅作统计研究与娱乐用途，不构成任何投注建议。

## 2. 工程结构

```
caipiao-yuce/
├── caipiao-yuce-backend/   Spring Boot 3.2 + Java 17 + Gradle + MyBatis Plus + MySQL + Redis + RabbitMQ + Flyway + SpringDoc
├── caipiao-yuce-web/       Next.js 14 App Router + TypeScript + Tailwind CSS
├── deploy/                 docker-compose（MySQL/Redis/RabbitMQ）与说明
└── docs/superpowers/       设计说明与实施计划
```

## 3. 数据模型（Flyway V1）

- `t_sys_user`：管理员账号（BCrypt 密码、AES 加密 TOTP 密钥、token_version）。
- `t_system_config`：动态配置（LLM 开关、当前厂商、各厂商 API_KEY/BASE_URL/MODEL_NAME，敏感值 AES-256-GCM 加密）。
- `t_lottery_draw`：开奖记录。字段：id、lottery_type(SSQ/DLT)、issue(7 位期号)、draw_date、front_numbers（SSQ 红球 6 个 / DLT 前区 5 个，逗号分隔升序）、back_numbers（SSQ 蓝球 1 个 / DLT 后区 2 个）、sales、pool_money、prize_detail(JSON)、source、create_time、update_time。唯一键 `(lottery_type, issue)`。
- `t_prediction_record`：预测记录。字段：id、user_id、lottery_type、target_issue、front_numbers、back_numbers、alternatives_json、local_candidates_json、llm_used、llm_provider、llm_model、llm_confidence、llm_reasoning、create_time。
- `t_user_number`：号码簿。字段：id、user_id、lottery_type、issue（可空）、front_numbers、back_numbers、note、create_time、update_time。

## 4. 核心规则

### 4.1 号码规则
- 双色球 SSQ：前区（红球）6 个互不相同，范围 1~33；后区（蓝球）1 个，范围 1~16。
- 大乐透 DLT：前区 5 个互不相同，范围 1~35；后区 2 个互不相同，范围 1~12。

### 4.2 中奖判定
- SSQ：6+1 一等奖；6+0 二等奖；5+1 三等奖；5+0 / 4+1 四等奖；4+0 / 3+1 五等奖；2+1 / 1+1 / 0+1 六等奖；其余未中奖。
- DLT：5+2 一等奖；5+1 二等奖；5+0 三等奖；4+2 四等奖；4+1 五等奖；3+2 六等奖；4+0 七等奖；3+1 / 2+2 八等奖；3+0 / 1+2 / 2+1 / 0+2 九等奖；其余未中奖。

### 4.3 在线数据源
- SSQ：`https://www.cwl.gov.cn/cwl_admin/front/cwlkj/search/kjxx/findDrawNotice?name=ssq&issueCount=100&pageNo={n}&pageSize=100`，需带 `Referer: https://www.cwl.gov.cn/`。解析 `result[].code/date/red/blue/sales/poolmoney/prizegrades`。
- DLT：`https://webapi.sporttery.cn/gateway/lottery/getHistoryPageListV1.qry?gameNo=85&provinceId=0&pageSize=100&isVerify=1&pageNo={n}`，需带 `Referer: https://static.sporttery.cn/`。解析 `value.list[].lotteryDrawNum/lotteryDrawResult/lotteryDrawTime/prizeLevelList`，期号统一补全为 7 位（如 `26149` → `2026149`）。
- 同步采用按 `(lottery_type, issue)` 幂等 upsert；支持定时任务（每天 22:00，可配置开关）与手动触发。同步完成后通过 RabbitMQ 发送通知消息并记录日志。

### 4.4 本地预测算法
基于最近 N 期（默认 100 期）计算：
- 每个号码出现频次、当前遗漏期数。
- 生成多注候选（默认 5 注）：热号延续、冷号回补、冷热均衡、遗漏回补、加权随机（确定性种子：彩种 + 目标期号，保证同一期结果可复现）。
- 每注返回策略名、号码、评分与说明。

### 4.5 LLM 融合
- 配置开关 `LLM_ENABLED`（默认 false）与 `LLM_PROVIDER`（默认 DEEPSEEK）。
- 支持厂商：GLM、DEEPSEEK、OPENAI、CLAUDE、MINIMAX、KIMI、GEMINI，每家独立配置 `{P}_API_KEY`、`{P}_BASE_URL`、`{P}_MODEL_NAME`。
- 客户端根据 Base URL/厂商自动选择协议：Anthropic Messages API（baseUrl 含 `anthropic` 或 provider=CLAUDE）、Gemini 原生 API、OpenAI Chat Completions 兼容 API。
- Prompt 注入近 50 期开奖、冷热/遗漏统计和本地候选，要求返回 JSON：`{frontNumbers, backNumbers, confidence, reasoning, alternatives}`。服务端校验号码合法性；LLM 未启用/未配置/调用失败时自动降级为仅本地候选并在响应中返回 `llmError`。
- 健康检查 `/api/config/check-llm` 支持使用页面未保存的临时配置发起最小对话请求并返回耗时。

### 4.6 认证
完全参照 bit_mq：
- 首次 `GET /api/auth/status` 返回 `initialized=false` 时前端跳转 `/setup`，调用 `POST /api/auth/setup` 创建唯一管理员。
- 密码 BCrypt；JWT Access(2h)/Refresh(7d)，Refresh Token 一次消费（Redis）；Redis 存 tokenVersion 实现改密/全局登出失效；登录失败 IP 限流（5 次/15 分钟）；TOTP 2FA 全流程；`/api/auth/profile`、`/api/auth/password/update`、`/api/auth/2fa/*`。
- Redis key 前缀使用 `caipiao:auth:`。

## 5. 接口清单

所有 POST 入参使用 `@RequestBody` DTO，路径不含变量，返回 `Result<T>`，DTO 带 `@Schema`。

### 认证 `/api/auth`
- GET `/status`；POST `/setup`、`/login`、`/login/2fa`、`/refresh`、`/logout`、`/password/update`、`/2fa/setup`、`/2fa/enable`、`/2fa/disable`；GET `/profile`。

### 配置 `/api/config`
- GET `/list`（脱敏配置列表）
- GET `/llm-providers`（厂商默认值、配置键、当前启用厂商）
- POST `/save`（保存单项配置）
- POST `/check-llm`（测试连通性）

### 开奖 `/api/lottery`
- GET `/types`：彩种规则元数据
- POST `/sync`：`{lotteryType?, pages?}` 手动同步
- POST `/draws`：`{lotteryType, page, size}` 分页查询
- GET `/latest?lotteryType=SSQ`：最新一期
- GET `/issue?lotteryType=SSQ&issue=2026150`：按期号查询

### 预测 `/api/predict`
- POST `/generate`：`{lotteryType, targetIssue?, includeLlm?, candidateCount?}`
- POST `/history`：`{lotteryType?, page, size}`

### 中奖 `/api/prize`
- POST `/check`：`{lotteryType, issue?, frontNumbers[], backNumbers[]}`

### 匹配 `/api/match`
- POST `/history`：`{lotteryType, frontNumbers[], backNumbers[], lastN?, minFrontMatch?, minBackMatch?}`

### 号码簿 `/api/number`
- POST `/save`、`/list`、`/delete`

## 6. 前端页面

- `/setup`：首次初始化管理员。
- `/login`：账号密码 + 2FA 动态码。
- `/`：主工作台（Server Component + 元数据 + JSON-LD），客户端子组件：
  - 开奖数据（同步按钮、最新开奖球展示、历史分页表）
  - 号码预测（选彩种/是否启用 LLM/生成、本地候选卡片、LLM 结论卡片、预测历史）
  - 中奖查询（球号选择器、期号选择、结果卡片、可保存到号码簿）
  - 历史匹配（球号选择器、最近 N 期、最小命中过滤、命中分布、匹配明细）
  - 大模型接入（厂商切换、Key/BaseURL/模型编辑、启用开关、测试连通性、保存）
  - 账户安全（修改用户名/密码、2FA 绑定与关闭、退出登录）

球号输入抽成通用 `NumberPicker` 组件，号码球展示抽成 `NumberBall` 组件，所有页面组件通过 `NetWorkController` 调接口。

## 7. 错误处理与验证

- 后端统一 `Result` 包装与 `GlobalExceptionHandler`；401 触发前端刷新令牌并重试一次，失败则清理会话跳登录。
- 号码校验失败返回 400 业务码与明确中文提示。
- 开奖数据源请求失败给出同步错误信息，不影响已入库数据。
- 编译验证：后端 `./gradlew compileJava`，前端 `npm run type-check && npm run build`。
