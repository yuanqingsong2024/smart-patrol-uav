#!/usr/bin/env bash
set -euo pipefail

# 一键清理环境脚本
# 用法：
#   bash scripts/cleanup-all.sh                # 清理 default 环境，保留卷
#   bash scripts/cleanup-all.sh mini           # 清理 mini 环境，保留卷
#   bash scripts/cleanup-all.sh full purge     # 清理 full 环境并删除卷

MODE="default"
PURGE=false

for arg in "$@"; do
  case "$arg" in
    mini|default|full)
      MODE="$arg"
      ;;
    purge)
      PURGE=true
      ;;
    *)
      echo "不支持的参数: $arg" >&2
      echo "用法: bash scripts/cleanup-all.sh [default|mini|full] [purge]" >&2
      exit 1
      ;;
  esac
done

case "$MODE" in
  mini)
    COMPOSE_FILE="docker-compose.mini.yml"
    ;;
  full)
    COMPOSE_FILE="docker-compose.full.yml"
    ;;
  *)
    COMPOSE_FILE="docker-compose.yml"
    ;;
esac

if ! command -v docker >/dev/null 2>&1; then
  echo "缺少 docker 命令，请先安装 Docker Desktop。" >&2
  exit 1
fi

if ! docker info >/dev/null 2>&1; then
  echo "Docker 引擎未启动，请先启动 Docker Desktop。" >&2
  exit 1
fi

ARGS=(down --remove-orphans)
if [ "$PURGE" = true ]; then
  ARGS+=(--volumes)
fi

echo "[cleanup] 模式: $MODE"
echo "[cleanup] Compose: $COMPOSE_FILE"
if [ "$PURGE" = true ]; then
  echo "[cleanup] 将删除卷数据。"
else
  echo "[cleanup] 默认保留卷数据。"
fi

docker compose -f "$COMPOSE_FILE" "${ARGS[@]}"

echo "清理完成。"
