#!/usr/bin/env bash
set -euo pipefail

# 一键部署前后端与依赖服务
# 用法：
#   bash scripts/deploy-all.sh                # 默认使用 docker-compose.yml
#   bash scripts/deploy-all.sh mini          # 使用 docker-compose.mini.yml
#   bash scripts/deploy-all.sh full          # 使用 docker-compose.full.yml
#   bash scripts/deploy-all.sh down          # 停止默认环境
#   bash scripts/deploy-all.sh full down     # 停止 full 环境

ROOT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
MODE="default"
ACTION="up"

for arg in "$@"; do
  case "$arg" in
    mini|default|full)
      MODE="$arg"
      ;;
    up|down|restart|logs|ps)
      ACTION="$arg"
      ;;
    *)
      echo "不支持的参数: $arg" >&2
      echo "用法: bash scripts/deploy-all.sh [mini|default|full] [up|down|restart|logs|ps]" >&2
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

run_compose() {
  docker compose -f "$COMPOSE_FILE" "$@"
}

cd "$ROOT_DIR"

case "$ACTION" in
  up)
    echo "[deploy] 模式: $MODE"
    echo "[deploy] Compose: $COMPOSE_FILE"
    run_compose up -d --build
    echo
    echo "部署完成。访问地址："
    echo "- 前端: http://localhost:15173"
    echo "- 后端: http://localhost:18080"
    if [ "$MODE" != "mini" ]; then
      echo "- MinIO: http://localhost:19001"
      echo "- Kafka: localhost:19092"
    fi
    echo
    echo "查看状态: bash scripts/deploy-all.sh $MODE ps"
    echo "查看日志: bash scripts/deploy-all.sh $MODE logs"
    ;;
  down)
    run_compose down
    ;;
  restart)
    run_compose down
    run_compose up -d --build
    ;;
  logs)
    run_compose logs --tail=200
    ;;
  ps)
    run_compose ps
    ;;
esac
