#!/bin/bash
set -e

# ==============================================================================
# 彩预测 · Lottery Insight - 一键 Docker 启动脚本
# ==============================================================================

echo "=================================================================="
echo "🚀 正在启动 彩预测 · Lottery Insight 系统 (全容器编排)..."
echo "=================================================================="

# 检查 Docker 命令
if ! command -v docker &> /dev/null; then
    echo "❌ 错误: 未检测到 Docker，请先安装 Docker Desktop 或 Docker Engine！"
    exit 1
fi

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

# 检查 .env 文件是否存在
if [ ! -f .env ]; then
    echo "📋 未发现 .env 文件，正在从 .env.example 生成默认环境变量配置..."
    cp .env.example .env
fi

echo "📦 正在拉取基础设施镜像并构建前后端容器 (请耐心等待初次构建)..."
docker compose up -d --build

# 读取宿主机对外暴露端口 (默认为 3400)
WEB_PORT=$(grep -E '^WEB_PORT=' .env 2>/dev/null | cut -d '=' -f2 | tr -d ' ' || echo "3400")
WEB_PORT=${WEB_PORT:-3400}

echo ""
echo "=================================================================="
echo "🎉 彩预测 · Lottery Insight 一键启动成功！"
echo "=================================================================="
echo "🌐 前端面板: http://localhost:${WEB_PORT} (系统唯一对外暴露端口)"
echo "🔒 内部服务隔离状态: MySQL、Redis、RabbitMQ、后端 Spring Boot 已全部封入内部虚拟网络"
echo "🔌 后端通信链路: /api/* 由前端统一同源反向代理到后端"
echo "💡 提示: 首次打开会跳转 /setup 初始化管理员账号，初始化完成后注册入口自动锁定。"
echo "🛑 如需停止运行系统，请在 deploy 目录下执行: ./stop.sh"
echo "=================================================================="
