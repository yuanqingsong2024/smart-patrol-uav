#!/usr/bin/env bash
set -euo pipefail

# 一键部署后的健康检查脚本
# 用法：
#   bash scripts/check-deploy.sh
#   bash scripts/check-deploy.sh mini
#   bash scripts/check-deploy.sh full

MODE="${1:-default}"

case "$MODE" in
  mini)
    COMPOSE_FILE="docker-compose.mini.yml"
    CHECK_EXTRA=false
    ;;
  full)
    COMPOSE_FILE="docker-compose.full.yml"
    CHECK_EXTRA=true
    ;;
  default)
    COMPOSE_FILE="docker-compose.yml"
    CHECK_EXTRA=true
    ;;
  *)
    echo "不支持的模式: $MODE" >&2
    echo "用法: bash scripts/check-deploy.sh [default|mini|full]" >&2
    exit 1
    ;;
esac

if ! command -v docker >/dev/null 2>&1; then
  echo "缺少 docker 命令。" >&2
  exit 1
fi

if ! command -v curl >/dev/null 2>&1; then
  echo "缺少 curl 命令。" >&2
  exit 1
  fi

if ! docker info >/dev/null 2>&1; then
  echo "Docker 引擎未启动，请先启动 Docker Desktop。" >&2
  exit 1
fi

echo "[1/4] 检查容器状态"
docker compose -f "$COMPOSE_FILE" ps

echo "[2/4] 检查前端首页"
curl -fsS http://localhost:15173 >/dev/null
echo "前端可访问: http://localhost:15173"

echo "[3/4] 检查后端健康接口"
curl -fsS http://localhost:18080/actuator/health
echo

if [ "$CHECK_EXTRA" = true ]; then
  echo "[4/4] 检查扩展服务端口"
  curl -fsS http://localhost:19001 >/dev/null && echo "MinIO 控制台可访问: http://localhost:19001"
  echo "Kafka 端口需容器级确认，请通过 compose ps 查看 19092 映射状态。"
else
  echo "[4/4] mini 模式不检查 MinIO/Kafka。"
fi

echo "健康检查完成。"
