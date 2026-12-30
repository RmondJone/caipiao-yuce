# 彩预测（caipiao-yuce）实施计划

日期：2026-12-30
Spec：`docs/superpowers/specs/2026-12-30-caipiao-yuce-design.md`

## 任务拆解

### Task 1：工程骨架与数据库迁移
- 创建 `caipiao-yuce-backend` Gradle 工程（复用 bit_mq Gradle wrapper，Spring Boot 3.2.12、Java 17、MyBatis Plus、Redis、RabbitMQ、Flyway、OkHttp、JJWT、Hutool、SpringDoc、Lombok）。
- `application.yml` / `application-dev.yml` / `logback-spring.xml`。
- `V1__init_schema.sql` 创建 5 张业务表并写入 LLM 配置种子数据。
- `CaipiaoApplication` 启动类。

### Task 2：公共层与认证体系
- 移植 `Result`、`ResultCode`、`BusinessException`、`GlobalExceptionHandler`。
- 移植 `AesCryptoUtil`、`JwtTokenProvider`、`AuthSessionStore`、`AuthPrincipal`、`JwtAuthenticationFilter`、`RestAuthenticationEntryPoint`、`TotpUtil`。
- 移植 `SysUser`、`SysUserMapper`、全部认证 DTO、`AuthService`、`AppAuthController`。
- `SecurityConfig` 放行认证入口与健康检查，其余需登录。
- 验证：`./gradlew compileJava`。

### Task 3：动态配置中心与 LLM 接入
- `SystemConfig`、`SystemConfigMapper`、`DynamicConfigService`、`ConfigChangeEvent`。
- LLM 配置元数据（7 厂商默认值）、统一 `LlmClient` 路由（OpenAI / Anthropic / Gemini）、`LlmHealthCheckService`、`LlmPromptBuilder`。
- `AppConfigController`：`/list`、`/llm-providers`、`/save`、`/check-llm`。
- 验证：`./gradlew compileJava`。

### Task 4：开奖数据抓取与查询
- `LotteryDraw`、`LotteryDrawMapper`、`LotteryType` 枚举与规则元数据。
- 数据源解析：SSQ（cwl.gov.cn）、DLT（sporttery.cn）；HTTP 请求带 Referer/UA，解析、期号规范化、upsert。
- `LotterySyncScheduler`、RabbitMQ 同步通知队列、`AppLotteryController`（types/sync/draws/latest/issue）。
- 验证：`./gradlew compileJava`。

### Task 5：预测、中奖判定、历史匹配、号码簿
- 本地预测引擎（冷热、遗漏、多种策略，确定性加权随机）。
- `PredictionService` 集成 LLM 融合与降级、预测历史落库。
- `LotteryRuleService`：号码合法性校验、常规比较、SSQ/DLT 奖级判定。
- `MatchService`：历史逐期比对、命中分布、明细。
- `UserNumber` 号码簿 CRUD。
- 控制器：`AppPredictController`、`AppPrizeController`、`AppMatchController`、`AppNumberController`。
- 验证：`./gradlew compileJava`。

### Task 6：Next.js 前端
- 脚手架：package.json、tsconfig、next.config.js（`/api` 代理到 3401）、tailwind、globals.css。
- 认证基础设施：tokenStorage、axios、NetWorkController、AuthProvider、LoginForm、SetupAccountForm、login/setup 页面。
- 业务组件：NumberBall、NumberPicker、DrawHistoryPanel、PredictionPanel、PrizeCheckPanel、HistoryMatchPanel、LlmSettingsPanel、AccountSecurityPanel、DashboardClient、页面 layout/page 元数据与 JSON-LD。
- 业务类型模型：lottery/config 请求与响应类型。
- 验证：`npm install && npm run type-check && npm run build`。

### Task 7：部署与文档
- `deploy/docker-compose.yml`（MySQL、Redis、RabbitMQ）。
- 根目录 `README.md`、`.gitignore`。
- 最终后端编译与前端构建检查。

## 约束
- 后端接口仅 GET/POST，POST 参数统一 `@RequestBody`，路径不带变量，DTO 全量 `@Schema`。
- 前端页面文件保持 Server Component 并导出 Metadata，交互抽到带 `'use client'` 子组件。
- 不写测试、不执行 git commit、不启动用户服务。
