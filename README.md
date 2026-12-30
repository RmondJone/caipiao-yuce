# 彩预测 · Lottery Insight

> 彩票开奖为独立随机事件，本项目所有统计分析与预测结果仅用于数据研究与娱乐参考，不构成任何投注建议，请理性购彩。

一个支持 **双色球（SSQ）** 与 **超级大乐透（DLT）** 的开奖数据分析与预测全栈系统：

- **开奖数据**：定时 + 手动在线抓取官方公开开奖数据，按「彩种 + 期号」幂等入库。
- **号码预测**：本地统计引擎（冷热号、遗漏值、冷热均衡、加权随机）生成多注候选，可选叠加用户自由接入的大模型进行融合分析；LLM 未配置或调用失败时自动降级为本地结果。
- **中奖查询**：按双色球 / 大乐透官方奖级规则判定指定期号（缺省最新一期）是否中奖。
- **历史匹配**：将任意号码与往期开奖逐期比对，统计命中组合分布（如 `红球 5 个 + 蓝球 1 个` 共多少期）并列出匹配明细。
- **号码簿**：保存常用号码，一键查询中奖。
- **用户登录**：首次初始化唯一管理员、JWT 双令牌 + Redis 会话、滑动续签、登录限流、TOTP 2FA、改密/改名、全局登出（参照 bit_mq 认证体系）。
- **大模型自由接入**：支持 GLM / DeepSeek / OpenAI / Claude / MiniMax / Kimi / Gemini，每个厂商可独立配置 API Key、Base URL、模型名，支持连通性测试与热更新；自动识别 OpenAI 兼容 / Anthropic 兼容 / Gemini 原生协议。

## 工程结构

```
caipiao-yuce/
├── caipiao-yuce-backend/   Spring Boot 3.2 + Java 17 + Gradle + MyBatis Plus + MySQL + Redis + RabbitMQ + Flyway
├── caipiao-yuce-web/       Next.js 14 (App Router) + TypeScript + Tailwind CSS
├── deploy/                 docker-compose（MySQL / Redis / RabbitMQ / 后端 / 前端）
└── docs/superpowers/       设计说明与实施计划
```

## 环境要求

- JDK 17+
- Node.js 18+（推荐 20/24）
- MySQL 8 / Redis 7 / RabbitMQ 3.13（可用 `deploy/docker-compose.yml` 一键启动）

## 快速启动

### 一键 Docker 部署（推荐，仅对外暴露前端 3400）

```bash
cd deploy
./start.sh        # 启动（首次会自动从 .env.example 生成 .env）
./stop.sh         # 停止（保留数据卷）
./stop.sh -v      # 停止并清空所有数据卷
```

- 对外仅暴露前端面板端口 `3400`（可用 `.env` 中的 `WEB_PORT` 覆盖），浏览器访问 http://localhost:3400
- MySQL / Redis / RabbitMQ / 后端均只在 Docker 内部网络 `caipiao-net` 中通信，不映射到宿主机
- 前端通过 `BACKEND_INTERNAL_URL=http://backend:3401` 反向代理 `/api/*` 到后端
- 可在 `deploy/.env` 中通过 `MYSQL_ROOT_PASSWORD`、`RABBITMQ_USERNAME`、`RABBITMQ_PASSWORD`、`CAIPIAO_JWT_SECRET`、`CAIPIAO_AES_KEY` 等变量覆盖默认配置（见 `deploy/.env.example`）
- RabbitMQ 默认账号为 `caipiao / caipiao123`（RabbitMQ 的 `guest` 账号仅允许本机回环连接，跨容器会被拒绝）

### 本地开发（宿主机直接运行前后端）

需本机自行安装并启动 MySQL 8 / Redis 7 / RabbitMQ 3.13（默认连接 `localhost:3306`、`localhost:6379`、`localhost:5672`，可用环境变量覆盖）。

```bash
cd caipiao-yuce-backend
./gradlew bootRun
```

数据库表结构与 LLM 配置种子由 Flyway `V1__init_schema.sql` 自动创建/迁移。
可通过环境变量覆盖连接配置，例如 `DB_HOST`、`DB_PORT`、`DB_USER`、`DB_PASSWORD`、`REDIS_HOST`、`RABBITMQ_HOST`、`CAIPIAO_AES_KEY`、`CAIPIAO_JWT_SECRET` 等，详见 `src/main/resources/application.yml`。

```bash
cd caipiao-yuce-web
npm install
npm run dev
```

前端已配置 `/api/*` 反向代理到 `http://127.0.0.1:3401`，浏览器访问 http://localhost:3400 。

## 首次使用流程

1. **初始化管理员**：首次打开会跳转 `/setup`，设置管理员用户名与密码（至少 8 位）。初始化完成后注册入口自动锁定。
2. **登录**：使用管理员账号登录；登录后可在「账户安全」中修改密码/用户名、开启或关闭 TOTP 2FA。
3. **同步开奖数据**：进入「开奖数据」，选择双色球或大乐透，点击「同步最新开奖」。系统同时每天 22:00 自动同步最新一期（可通过 `LOTTERY_SYNC_ENABLED` / `LOTTERY_SYNC_CRON` 调整）。
4. **配置大模型（可选）**：进入「大模型接入」，选择厂商，填写 API Key / Base URL / 模型名，先「测试连通性」，再勾选开启总开关并切换默认调用厂商，最后「保存配置」。
5. **号码预测**：进入「号码预测」，选择彩种与候选注数，可勾选是否启用大模型融合，点击「生成下期预测」。
6. **中奖查询 / 历史匹配 / 号码簿**：按页面提示选号即可。

## 大模型配置说明

动态配置项存储在 `t_system_config`，敏感 Key 使用 AES-256-GCM 加密，查询接口返回脱敏值。所有厂商支持以下配置键：

- `LLM_ENABLED`：`true` / `false`
- `LLM_PROVIDER`：当前启用厂商，如 `DEEPSEEK`
- `{PROVIDER}_API_KEY`、`{PROVIDER}_BASE_URL`、`{PROVIDER}_MODEL_NAME`

默认配置：

| 厂商 | 默认 Base URL | 默认模型 |
|---|---|---|
| GLM | https://open.bigmodel.cn/api/anthropic | glm-5.3 |
| DEEPSEEK | https://api.deepseek.com/v1 | deepseek-chat |
| OPENAI | https://api.openai.com/v1 | gpt-4o |
| CLAUDE | https://api.anthropic.com | claude-3-5-sonnet-20241022 |
| MINIMAX | https://api.minimax.cn/anthropic | MiniMax-M3 |
| KIMI | https://api.moonshot.cn/v1 | kimi-k3.1-pro |
| GEMINI | https://generativelanguage.googleapis.com | gemini-1.5-pro |

协议识别规则：Base URL 含 `anthropic` 或厂商为 `CLAUDE` 时使用 Anthropic Messages API；厂商为 `GEMINI` 且 Base URL 不是 OpenAI 兼容地址时使用 Gemini 原生 `generateContent`；其余使用 OpenAI 兼容 `/chat/completions`。

## 开奖数据源

- 双色球：中国福利彩票官网公开接口 `https://www.cwl.gov.cn/cwl_admin/front/cwlkj/search/kjxx/findDrawNotice?name=ssq...`
- 大乐透：中国体彩网公开接口 `https://webapi.sporttery.cn/gateway/lottery/getHistoryPageListV1.qry?gameNo=85...`

期号统一为 7 位（大乐透 `26149` 自动补全为 `2026149`）。同步使用 `(lottery_type, issue)` 唯一键幂等 upsert，并保留奖级明细用于中奖查询展示。

## 主要接口

所有接口返回 `{ code: 200, message: "操作成功", data, timestamp }`；仅使用 GET / POST，POST 参数统一 JSON Body，路径不含变量。

| 模块 | 接口 |
|---|---|
| 认证 | `GET /api/auth/status`、`POST /api/auth/setup`、`POST /api/auth/login`、`POST /api/auth/login/2fa`、`POST /api/auth/refresh`、`POST /api/auth/logout`、`GET /api/auth/profile`、`POST /api/auth/password/update`、`POST /api/auth/2fa/setup`、`POST /api/auth/2fa/enable`、`POST /api/auth/2fa/disable` |
| 配置/LLM | `GET /api/config/list`、`GET /api/config/llm-providers`、`POST /api/config/save`、`POST /api/config/check-llm` |
| 开奖 | `GET /api/lottery/types`、`POST /api/lottery/sync`、`POST /api/lottery/draws`、`GET /api/lottery/latest?lotteryType=SSQ`、`GET /api/lottery/issue?lotteryType=SSQ&issue=2026150` |
| 预测 | `POST /api/predict/generate`、`POST /api/predict/history` |
| 中奖 | `POST /api/prize/check` |
| 匹配 | `POST /api/match/history` |
| 号码簿 | `POST /api/number/save`、`POST /api/number/list`、`POST /api/number/delete` |

## 构建与检查

```bash
# 后端编译
cd caipiao-yuce-backend && ./gradlew compileJava

# 前端类型检查与生产构建
cd caipiao-yuce-web && npm run type-check && npm run build
```
