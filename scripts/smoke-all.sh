#!/usr/bin/env bash
set -euo pipefail

# 一键 smoke 验收脚本
# 用法：
#   bash scripts/smoke-all.sh
#   bash scripts/smoke-all.sh mini
#   bash scripts/smoke-all.sh full
# 真实 Cloud 严格模式示例：
#   CLOUD_SMOKE_PROFILE=live \
#   EXPECT_MQTT_ENABLED=true \
#   EXPECT_HTTP_CONFIGURED=true \
#   EXPECT_CREDENTIALS_CONFIGURED=true \
#   MIN_SUBSCRIBED_TOPICS=1 \
#   REQUIRE_LAST_INBOUND=true \
#   bash scripts/smoke-all.sh mini

MODE="${1:-default}"
ROOT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
CLOUD_SMOKE_PROFILE="${CLOUD_SMOKE_PROFILE:-default}"

case "$MODE" in
  mini|default|full)
    ;;
  *)
    echo "不支持的模式: $MODE" >&2
    echo "用法: bash scripts/smoke-all.sh [default|mini|full]" >&2
    exit 1
    ;;
esac

case "$CLOUD_SMOKE_PROFILE" in
  default|live)
    ;;
  *)
    echo "不支持的 CLOUD_SMOKE_PROFILE: $CLOUD_SMOKE_PROFILE" >&2
    echo "可选: default / live" >&2
    exit 1
    ;;
esac

cd "$ROOT_DIR"

echo "[smoke] 1/4 健康检查"
bash scripts/check-deploy.sh "$MODE"

echo
echo "[smoke] 2/4 主链路联调"
bash scripts/api-smoke.sh

echo
echo "[smoke] 3/4 Cloud 状态检查"
if [ "$CLOUD_SMOKE_PROFILE" = "live" ]; then
  export EXPECT_MQTT_ENABLED="${EXPECT_MQTT_ENABLED:-true}"
  export EXPECT_HTTP_CONFIGURED="${EXPECT_HTTP_CONFIGURED:-true}"
  export EXPECT_CREDENTIALS_CONFIGURED="${EXPECT_CREDENTIALS_CONFIGURED:-true}"
  export MIN_SUBSCRIBED_TOPICS="${MIN_SUBSCRIBED_TOPICS:-1}"
  export REQUIRE_LAST_INBOUND="${REQUIRE_LAST_INBOUND:-true}"
  echo "Cloud 状态检查使用 live 严格模式。"
fi
bash scripts/cloud-status-smoke.sh

echo
if [ -n "${MEDIA_CALLBACK_SECRET:-${CALLBACK_SECRET:-}}" ]; then
  echo "[smoke] 4/4 媒体闭环联调"
  bash scripts/media-smoke.sh
else
  echo "[smoke] 4/4 媒体闭环联调已跳过（未设置 MEDIA_CALLBACK_SECRET）"
fi

echo
echo "Smoke 验收完成。"
