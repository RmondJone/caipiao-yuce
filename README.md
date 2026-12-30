<div align="center">

# 🎯 彩预测 · Lottery Insight

**双色球 & 超级大乐透 · 开奖数据分析与智能预测全栈平台**

[![Java](https://img.shields.io/badge/Java-17-ED8B00?style=flat-square&logo=openjdk&logoColor=white)](https://adoptium.net/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2-6DB33F?style=flat-square&logo=springboot&logoColor=white)](https://spring.io/projects/spring-boot)
[![Next.js](https://img.shields.io/badge/Next.js-14-000000?style=flat-square&logo=nextdotjs&logoColor=white)](https://nextjs.org/)
[![TypeScript](https://img.shields.io/badge/TypeScript-5-3178C6?style=flat-square&logo=typescript&logoColor=white)](https://www.typescriptlang.org/)
[![MySQL](https://img.shields.io/badge/MySQL-8.0-4479A1?style=flat-square&logo=mysql&logoColor=white)](https://www.mysql.com/)
[![Redis](https://img.shields.io/badge/Redis-7-DC382D?style=flat-square&logo=redis&logoColor=white)](https://redis.io/)
[![RabbitMQ](https://img.shields.io/badge/RabbitMQ-3.13-FF6600?style=flat-square&logo=rabbitmq&logoColor=white)](https://www.rabbitmq.com/)
[![Docker](https://img.shields.io/badge/Docker-Compose-2496ED?style=flat-square&logo=docker&logoColor=white)](https://docs.docker.com/compose/)
[![License](https://img.shields.io/badge/License-MIT--NC-orange?style=flat-square)](./LICENSE)
[![AI Training](https://img.shields.io/badge/AI%20Training-Prohibited-critical?style=flat-square)](./AI_USAGE_POLICY.md)

</div>

> [!WARNING]
> **理性购彩提示**：彩票开奖属于独立随机事件，本项目所有统计分析与预测结果仅用于数据研究与娱乐参考，**不构成任何投注建议**，不保证任何中奖结果。请理性购彩，量力而行。
>
> **合规声明**：本项目为个人开源的数据分析工具，**与福利彩票、体育彩票官方无任何关联，未获官方授权**；仅供 18 岁以上成年人用于学习研究与娱乐参考，**严禁用于任何非法赌博、私彩或诱导投注场景**。

---

## 🏆 中奖了？记得带作者分！！

> [!TIP]
> 本项目免费开源、不抽成、不收会员费。但如果你真的靠它中了大奖——
> **记着带作者分一点！毕竟你的钱看着好眼熟，有点像我的 🤝**

<p align="center">
  <img src="./docs/images/win-share-meme.jpg" alt="你的钱看着好眼熟 —— 有点像我的，中奖了记得带作者分！！" width="320" />
</p>

---

## ✨ 项目简介

**彩预测（Lottery Insight）** 是一个面向双色球（SSQ）与超级大乐透（DLT）的开奖数据分析与预测全栈系统。它把「开奖数据同步 → 本地统计建模 → 多厂商大模型融合 → 定时预测推送 → 中奖核验 → 历史匹配」完整串联，开箱即用，也支持自由接入你偏好的大模型。

- 🎲 **双彩种支持**：双色球、超级大乐透官方规则全覆盖
- 🔄 **开奖自动同步**：定时任务 + 手动触发，按「彩种 + 期号」幂等入库
- 🧠 **本地预测引擎**：冷热号、遗漏值、冷热均衡、加权随机多策略生成候选
- 🤖 **大模型自由接入**：GLM / DeepSeek / OpenAI / Claude / MiniMax / Kimi / Gemini 七家厂商，可独立配置与热更新
- 📮 **定时预测推送**：支持按「周几 + 时间」配置多条推送规则（可新增 / 编辑 / 删除），自动为双色球 / 大乐透生成预测并推送到钉钉 / 飞书机器人，支持加签校验、测试推送与立即执行
- 🏆 **中奖精准判定**：严格遵循官方奖级规则，一键核对任意期号
- 📊 **历史匹配分析**：输入号码与往期逐期比对，输出命中组合分布与明细
- 📱 **扫票一键查询**：识别彩票二维码，自动解析期号与号码并核对中奖
- 📒 **号码簿管理**：收藏常用号码，随时一键查奖
- 🔐 **企业级认证体系**：JWT 双令牌 + Redis 会话 + 滑动续签 + TOTP 2FA + 登录限流

---

## 🚀 核心特性

| 模块 | 能力说明 |
|---|---|
| **开奖数据** | 对接中国福利彩票、中国体彩网官方公开接口；支持分页拉取、定时同步（默认每天 22:00）、手动同步；保留销售额、奖池与奖级明细 |
| **号码预测** | 基于近 N 期开奖统计频次与遗漏，默认生成 5 注候选；每注附带策略名、评分与说明，确定性种子保证结果可复现 |
| **定时推送** | 支持配置多条推送规则（周几多选 + 推送时间 + 彩种 + 渠道 + 候选注数 + 大模型开关），规则可新增 / 编辑 / 删除；定时为双色球 / 大乐透生成预测并推送至钉钉 / 飞书自定义机器人，支持加签密钥与测试推送 |
| **LLM 融合分析** | 将冷热/遗漏统计与本地候选注入 Prompt，要求模型返回结构化 JSON 并校验合法性；未配置或调用失败时自动降级为本地结果 |
| **中奖查询** | 按 SSQ / DLT 官方奖级规则判定指定期号（缺省最新一期）；支持手动选号或扫码自动识别 |
| **历史匹配** | 统计「红球 N 个 + 蓝球 M 个」等命中组合在往期中出现的期数与明细，支持最近 N 期与最小命中过滤 |
| **号码簿** | 保存常用号码与备注，支持一键中奖查询与选号复用 |
| **账户安全** | 首次初始化唯一管理员；改密/改名、TOTP 2FA、全局登出、登录失败限流 |

---

## 📸 界面预览

| 🎲 开奖数据 | 🔮 号码预测 / 定时推送 |
|:---:|:---:|
| <img src="./docs/images/yuce_1.png" alt="开奖数据页面" width="100%" /> | <img src="./docs/images/yuce_2.png" alt="号码预测与定时推送页面" width="100%" /> |
| 定时同步福彩 / 体彩官方开奖，展示销售额、奖池、奖级明细与历史开奖记录 | 按「周几 + 时间」配置推送规则，推送至钉钉 / 飞书，并在预测历史中自动核验是否中奖 |

| 🏆 中奖查询 |
|:---:|
| <img src="./docs/images/yuce_3.png" alt="中奖查询页面" width="100%" /> |
| 支持单式 / 复式投注选号，严格按官方奖级规则判定中奖结果并展示奖级明细 |

---

## 🧱 技术栈

| 层次 | 技术选型 |
|---|---|
| **后端** | Spring Boot 3.2 · Java 17 · Gradle · MyBatis Plus · Spring Security · Flyway · SpringDoc OpenAPI · JWT (jjwt) |
| **存储与中间件** | MySQL 8 · Redis 7（会话与令牌）· RabbitMQ 3.13（同步消息通知） |
| **前端** | Next.js 14（App Router）· React 18 · TypeScript · Tailwind CSS · Axios · lucide-react |
| **部署** | Docker Compose · 多阶段构建镜像 |
| **安全** | BCrypt 密码哈希 · AES-256-GCM 敏感配置加密 · TOTP 2FA · IP 登录限流 |

---

## 🏗️ 系统架构

```mermaid
flowchart LR
    U["🌐 浏览器 / 移动端"] --> W["Next.js Web :3400"]
    W -->|"反向代理 /api/*"| B["Spring Boot API :3401"]
    B --> DB[("MySQL 8")]
    B --> R[("Redis 7")]
    B --> MQ["RabbitMQ 3.13"]
    B -->|"HTTP 抓取"| CWL["福彩官网 SSQ"]
    B -->|"HTTP 抓取"| SPT["体彩网 DLT"]
    B -->|"OpenAI / Anthropic / Gemini 协议"| LLM["大模型服务商"]
    B -->|"Webhook 推送"| IM["钉钉 / 飞书机器人"]
    S["定时任务 22:00 开奖同步"] --> B
    S2["定时任务 每日预测推送"] --> B
```

### 工程结构

```text
caipiao-yuce/
├── caipiao-yuce-backend/   Spring Boot 3.2 后端服务（124 个 Java 源文件）
│   ├── controller/         REST 接口层（统一 Result 包装 + DTO）
│   ├── service/            业务逻辑层（认证、预测、中奖、匹配等）
│   ├── lottery/            彩种规则、数据源抓取与解析
│   ├── brain/              本地统计预测引擎与 LLM 融合
│   ├── mq/                 RabbitMQ 同步消息与监听
│   ├── scheduler/          定时任务（开奖数据同步、每日预测推送）
│   ├── config/             安全、Redis、RabbitMQ、MyBatis Plus 配置
│   ├── domain/             实体、DTO、VO
│   ├── mapper/             MyBatis Plus Mapper
│   └── resources/db/       Flyway 数据库迁移脚本
├── caipiao-yuce-web/       Next.js 14 前端面板（App Router + TypeScript + Tailwind）
├── deploy/                 Docker Compose、启停脚本与环境变量模板
└── docs/superpowers/       设计说明与实施计划
```

---

## ⚡ 快速开始

### 方式一：Docker 一键部署（推荐）

> 仅需宿主机安装 Docker 与 Docker Compose。

```bash
cd deploy
./start.sh          # 启动（首次自动从 .env.example 生成 .env）
./stop.sh           # 停止（保留数据卷）
./stop.sh -v        # 停止并清空所有数据卷
```

启动完成后访问 👉 **http://localhost:3400**

**部署说明：**

- 对外仅暴露前端面板端口 `3400`（可通过 `.env` 中的 `WEB_PORT` 覆盖）
- MySQL / Redis / RabbitMQ / 后端均仅在 Docker 内部网络 `caipiao-net` 中通信，不映射宿主机端口
- 前端通过 `BACKEND_INTERNAL_URL=http://backend:3401` 将 `/api/*` 反向代理至后端
- RabbitMQ 默认账号 `caipiao / caipiao123`（`guest` 账号仅限本机回环连接，跨容器会被拒绝）
- 敏感配置可通过 `deploy/.env` 覆盖：`MYSQL_ROOT_PASSWORD`、`RABBITMQ_USERNAME`、`RABBITMQ_PASSWORD`、`CAIPIAO_JWT_SECRET`、`CAIPIAO_AES_KEY` 等（详见 `deploy/.env.example`）

> [!IMPORTANT]
> `deploy/.env.example` 与 `application.yml` 中的密码、AES 密钥均为**演示默认值**。生产环境或公网部署前，请务必替换为强随机值，并妥善保管 `.env` 文件（已被 `.gitignore` 忽略，切勿提交到仓库）。

### 方式二：本地开发

**环境要求：** JDK 17+ · Node.js 18+（推荐 20/24）· 本机运行 MySQL 8 / Redis 7 / RabbitMQ 3.13

```bash
# 1. 启动后端（默认连接 localhost:3306 / 6379 / 5672）
cd caipiao-yuce-backend
./gradlew bootRun

# 2. 启动前端
cd caipiao-yuce-web
npm install
npm run dev
```

数据库表结构与 LLM / 推送配置种子由 Flyway 迁移脚本（`V1__init_schema.sql`、`V2__widen_user_number_columns.sql`、`V3__predict_push_config.sql`、`V4__push_rule_table.sql`）自动完成。连接配置可用环境变量覆盖：`DB_HOST`、`DB_PORT`、`DB_USER`、`DB_PASSWORD`、`REDIS_HOST`、`RABBITMQ_HOST`、`CAIPIAO_AES_KEY`、`CAIPIAO_JWT_SECRET` 等，详见 `src/main/resources/application.yml`。

浏览器访问 **http://localhost:3400**，前端已配置 `/api/*` 代理至 `http://127.0.0.1:3401`。

---

## 🧭 首次使用流程

1. **初始化管理员** — 首次打开自动跳转 `/setup`，设置管理员用户名与密码（至少 8 位），完成后注册入口自动锁定
2. **登录** — 使用管理员账号登录；可在「账户安全」中修改密码/用户名、开启或关闭 TOTP 2FA
3. **同步开奖数据** — 进入「开奖数据」，选择双色球或大乐透并点击「同步最新开奖」；系统同时每天 22:00 自动同步（可通过 `LOTTERY_SYNC_ENABLED` / `LOTTERY_SYNC_CRON` 调整）
4. **配置大模型（可选）** — 进入「大模型接入」，选择厂商，填写 API Key / Base URL / 模型名，先「测试连通性」，再开启总开关并切换默认厂商，最后「保存配置」
5. **号码预测** — 进入「号码预测」，选择彩种与候选注数，可勾选启用大模型融合，点击「生成下期预测」
6. **定时预测推送（可选）** — 在「号码预测」页展开「定时预测推送（钉钉 / 飞书）」，先填写并保存机器人 Webhook 与加签密钥，再「新增规则」选择周几、时间、彩种与渠道，可随时编辑 / 删除规则或启用 / 停用，并支持「测试推送」与「立即执行」
7. **中奖查询 / 历史匹配 / 号码簿** — 按页面提示选号，或使用「扫码一键查询」识别彩票二维码

---

## 🤖 大模型接入说明

动态配置项存储在 `t_system_config`，敏感 Key 使用 **AES-256-GCM** 加密落库，查询接口仅返回脱敏值。所有厂商支持以下配置键：

- `LLM_ENABLED`：`true` / `false`
- `LLM_PROVIDER`：当前启用厂商，如 `DEEPSEEK`
- `{PROVIDER}_API_KEY`、`{PROVIDER}_BASE_URL`、`{PROVIDER}_MODEL_NAME`

### 默认厂商配置

| 厂商 | 默认 Base URL | 默认模型 |
|---|---|---|
| GLM | `https://open.bigmodel.cn/api/anthropic` | `glm-5.3` |
| DEEPSEEK | `https://api.deepseek.com/v1` | `deepseek-chat` |
| OPENAI | `https://api.openai.com/v1` | `gpt-4o` |
| CLAUDE | `https://api.anthropic.com` | `claude-3-5-sonnet-20241022` |
| MINIMAX | `https://api.minimax.cn/anthropic` | `MiniMax-M3` |
| KIMI | `https://api.moonshot.cn/v1` | `kimi-k3.1-pro` |
| GEMINI | `https://generativelanguage.googleapis.com` | `gemini-1.5-pro` |

### 协议自动识别

- Base URL 含 `anthropic` 或厂商为 `CLAUDE` → **Anthropic Messages API**
- 厂商为 `GEMINI` 且 Base URL 非 OpenAI 兼容地址 → **Gemini 原生 `generateContent`**
- 其余厂商 → **OpenAI 兼容 `/chat/completions`**

---

## 📮 定时预测推送

配置入口位于「号码预测」页的「定时预测推送（钉钉 / 飞书）」面板，分为两部分：

**1. 推送渠道配置**（存储在 `t_system_config` 的 `PUSH` 分组，Webhook 与加签密钥使用 **AES-256-GCM** 加密落库）：

- `PUSH_DINGTALK_WEBHOOK` / `PUSH_DINGTALK_SECRET`：钉钉机器人 Webhook 与加签密钥
- `PUSH_FEISHU_WEBHOOK` / `PUSH_FEISHU_SECRET`：飞书机器人 Webhook 与签名校验密钥

**2. 定时推送规则**（存储在 `t_push_rule` 表，可配置多条，支持新增 / 编辑 / 删除 / 启停）：

- `name`：规则名称；`enabled`：是否启用
- `weekdays`：推送星期多选（`1`=周一 … `7`=周日）
- `push_time`：推送时间 `HH:mm`（按服务器时区，Docker 默认 `Asia/Shanghai`）
- `lottery_types`：参与预测的彩种（默认 `SSQ,DLT`）
- `include_llm` / `candidate_count`：是否启用大模型融合与本地候选注数
- `channels`：推送渠道（二选一：`DINGTALK` 或 `FEISHU`）
- `last_push_time` / `last_push_result`：该规则最近一次执行时间与结果

调度器每分钟检查一次已启用规则，命中「当前星期 + 当前时间」后按规则执行（Redis 按规则 + 分钟去重），生成预测并推送到已配置 Webhook 的所选渠道，同时更新规则最近执行记录与预测历史。推送内容包含推荐号码、本地引擎说明、大模型结论（置信度 / 理由 / 备选）及本地候选；支持按渠道发送测试消息与按规则「立即执行」。

---

## 🔌 开奖数据源

| 彩种 | 官方公开接口 |
|---|---|
| 双色球（SSQ） | `https://www.cwl.gov.cn/cwl_admin/front/cwlkj/search/kjxx/findDrawNotice?name=ssq...` |
| 超级大乐透（DLT） | `https://webapi.sporttery.cn/gateway/lottery/getHistoryPageListV1.qry?gameNo=85...` |

期号统一为 7 位（大乐透 `26149` 自动补全为 `2026149`）。同步采用 `(lottery_type, issue)` 唯一键幂等 upsert，并保留奖级明细与销售额、奖池数据，供中奖查询与面板展示。

> 数据同步默认低频执行，可通过 `LOTTERY_SYNC_ENABLED=false` 关闭定时同步；请遵守数据来源网站的使用条款，勿进行高频或大规模抓取。

---

## 📚 接口一览

所有接口统一返回 `{ code: 200, message: "操作成功", data, timestamp }`；仅使用 GET / POST，POST 参数统一为 JSON Body，路径不含路径变量。后端同时集成 SpringDoc OpenAPI（`/swagger-ui.html`）。

| 模块 | 接口 |
|---|---|
| **认证** | `GET /api/auth/status` · `POST /api/auth/setup` · `POST /api/auth/login` · `POST /api/auth/login/2fa` · `POST /api/auth/refresh` · `POST /api/auth/logout` · `GET /api/auth/profile` · `POST /api/auth/password/update` · `POST /api/auth/2fa/setup` · `POST /api/auth/2fa/enable` · `POST /api/auth/2fa/disable` |
| **配置 / LLM** | `GET /api/config/list` · `GET /api/config/llm-providers` · `POST /api/config/save` · `POST /api/config/check-llm` |
| **开奖** | `GET /api/lottery/types` · `POST /api/lottery/sync` · `POST /api/lottery/draws` · `GET /api/lottery/latest?lotteryType=SSQ` · `GET /api/lottery/issue?lotteryType=SSQ&issue=2026150` |
| **预测** | `POST /api/predict/generate` · `POST /api/predict/history` · `POST /api/predict/history/clear` |
| **推送** | `GET /api/push/config` · `POST /api/push/channel/save` · `POST /api/push/rule/save` · `POST /api/push/rule/delete` · `POST /api/push/test` · `POST /api/push/execute` |
| **中奖** | `POST /api/prize/check` |
| **匹配** | `POST /api/match/history` |
| **号码簿** | `POST /api/number/save` · `POST /api/number/list` · `POST /api/number/delete` |

---

## 📄 开源许可

本项目采用自定义的 **MIT-NC（MIT Non-Commercial）** 许可证，详见 [`LICENSE`](./LICENSE) 与 [`AI_USAGE_POLICY.md`](./AI_USAGE_POLICY.md)：

- ✅ 允许个人及非商业用途的使用、复制、修改与分发（需保留版权与许可声明）
- ❌ **禁止任何商业使用**（出售、付费服务、SaaS、广告变现、打包进商业产品等），如需商用须事先取得书面许可
- ❌ **禁止任何 AI 爬取、抓取与模型训练**：不得爬取、批量采集本仓库源码或文档，用于训练、微调、评估、蒸馏或改进任何 AI / 机器学习模型，或构建相关数据集
- ℹ️ 由于包含非商业与 AI 使用限制，本项目属于 **source-available** 许可，而非 OSI 定义的开源许可

---

## ✅ 构建与检查

```bash
# 后端编译
cd caipiao-yuce-backend && ./gradlew compileJava

# 前端类型检查 & 生产构建
cd caipiao-yuce-web && npm run type-check && npm run build
```

---

<div align="center">

**🎈 彩预测 · Lottery Insight**

*以数据视角理解随机，以工程精神打磨工具*

<sub>仅供数据研究与娱乐参考 · 理性购彩，快乐生活</sub>

<sub>🏆 万一中奖了，记得带作者分一点 —— 你的钱看着好眼熟，有点像我的 😉</sub>

</div>
