#!/usr/bin/env bash
set -euo pipefail

# 单命令总控脚本：部署 → 健康检查 → smoke 验收
# 用法：
#   bash scripts/run-all.sh
#   bash scripts/run-all.sh mini
#   bash scripts/run-all.sh full
#   bash scripts/run-all.sh full deploy-only
#   bash scripts/run-all.sh default cleanup purge

MODE="default"
ACTION="all"
PURGE=""

for arg in "$@"; do
  case "$arg" in
    mini|default|full)
      MODE="$arg"
      ;;
    all|deploy-only|check-only|smoke-only|cleanup)
      ACTION="$arg"
      ;;
    purge)
      PURGE="purge"
      ;;
    *)
      echo "不支持的参数: $arg" >&2
      echo "用法: bash scripts/run-all.sh [default|mini|full] [all|deploy-only|check-only|smoke-only|cleanup] [purge]" >&2
      exit 1
      ;;
  esac
done

ROOT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT_DIR"

run_deploy() {
  echo "[run-all] 执行部署"
  bash scripts/deploy-all.sh "$MODE" up
}

run_check() {
  echo "[run-all] 执行健康检查"
  bash scripts/check-deploy.sh "$MODE"
}

run_smoke() {
  echo "[run-all] 执行 smoke 验收"
  bash scripts/smoke-all.sh "$MODE"
}

run_cleanup() {
  echo "[run-all] 执行环境清理"
  if [ -n "$PURGE" ]; then
    bash scripts/cleanup-all.sh "$MODE" purge
  else
    bash scripts/cleanup-all.sh "$MODE"
  fi
}

case "$ACTION" in
  all)
    run_deploy
    echo
    run_check
    echo
    run_smoke
    ;;
  deploy-only)
    run_deploy
    ;;
  check-only)
    run_check
    ;;
  smoke-only)
    run_smoke
    ;;
  cleanup)
    run_cleanup
    ;;
esac

echo
echo "[run-all] 执行完成。模式: $MODE，动作: $ACTION"
