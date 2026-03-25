#!/usr/bin/env bash
set -euo pipefail

# DJI 环境变量预检脚本
# 用法：
#   bash scripts/dji-env-check.sh
#   DJI_ENV_FILE=.env.dji bash scripts/dji-env-check.sh

ENV_FILE="${DJI_ENV_FILE:-.env.dji}"

if [ ! -f "$ENV_FILE" ]; then
  echo "未找到 DJI 环境文件: $ENV_FILE" >&2
  echo "可先执行: cp .env.dji.example .env.dji" >&2
  exit 1
fi

set -a
# shellcheck disable=SC1090
. "$ENV_FILE"
set +a

errors=()

require_value() {
  local key="$1"
  local value="${!key:-}"
  if [ -z "$value" ]; then
    errors+=("$key 未配置")
  fi
}

require_value "DJI_APP_ID"
require_value "DJI_APP_KEY"
require_value "DJI_APP_SECRET"
require_value "DJI_APP_LICENSE"
require_value "DJI_HTTP_BASE_URL"
require_value "DJI_MQTT_ENABLED"

case "${DJI_MQTT_ENABLED:-}" in
  true|false)
    ;;
  *)
    errors+=("DJI_MQTT_ENABLED 仅允许 true 或 false")
    ;;
esac

if [ "${DJI_MQTT_ENABLED:-false}" = "true" ]; then
  require_value "DJI_MQTT_BROKER_URL"
  require_value "DJI_MQTT_CLIENT_ID"
  require_value "DJI_MQTT_USERNAME"
  require_value "DJI_MQTT_PASSWORD"
  require_value "DJI_MQTT_DEFAULT_TOPICS"
fi

if [ -n "${DJI_MQTT_DEFAULT_TOPICS:-}" ] && [[ "${DJI_MQTT_DEFAULT_TOPICS}" != *"/"* ]]; then
  errors+=("DJI_MQTT_DEFAULT_TOPICS 看起来不是合法主题列表")
fi

if [ ${#errors[@]} -gt 0 ]; then
  echo "DJI 环境预检失败：" >&2
  for err in "${errors[@]}"; do
    echo "- $err" >&2
  done
  exit 1
fi

echo "DJI 环境预检通过：$ENV_FILE"
