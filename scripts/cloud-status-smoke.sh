#!/usr/bin/env bash
set -euo pipefail

# Cloud Adapter 状态检查脚本
# 使用方式：
#   BASE_URL=http://localhost:18080 SMOKE_USERNAME=superadmin SMOKE_PASSWORD=admin123 bash scripts/cloud-status-smoke.sh
# 真实环境示例：
#   BASE_URL=http://localhost:18080 \
#   SMOKE_USERNAME=superadmin \
#   SMOKE_PASSWORD=admin123 \
#   EXPECT_MQTT_ENABLED=true \
#   EXPECT_HTTP_CONFIGURED=true \
#   EXPECT_CREDENTIALS_CONFIGURED=true \
#   MIN_SUBSCRIBED_TOPICS=1 \
#   REQUIRE_LAST_INBOUND=false \
#   bash scripts/cloud-status-smoke.sh

BASE_URL="${BASE_URL:-http://localhost:18080}"
API_BASE="${API_BASE:-${BASE_URL%/}/api}"
SMOKE_USERNAME="${SMOKE_USERNAME:-superadmin}"
SMOKE_PASSWORD="${SMOKE_PASSWORD:-admin123}"
EXPECT_MQTT_ENABLED="${EXPECT_MQTT_ENABLED:-}"
EXPECT_HTTP_CONFIGURED="${EXPECT_HTTP_CONFIGURED:-}"
EXPECT_CREDENTIALS_CONFIGURED="${EXPECT_CREDENTIALS_CONFIGURED:-}"
MIN_SUBSCRIBED_TOPICS="${MIN_SUBSCRIBED_TOPICS:-0}"
REQUIRE_LAST_INBOUND="${REQUIRE_LAST_INBOUND:-false}"

require_cmd() {
  if ! command -v "$1" >/dev/null 2>&1; then
    echo "缺少依赖命令: $1" >&2
    exit 1
  fi
}

require_cmd curl
require_cmd node

echo "[1/2] 登录获取 token"
login_payload=$(cat <<EOF
{"username":"${SMOKE_USERNAME}","password":"${SMOKE_PASSWORD}"}
EOF
)
login_resp=$(curl -sS -X POST "${API_BASE}/auth/login" -H "Content-Type: application/json" -d "${login_payload}")
token=$(printf '%s' "${login_resp}" | node -e "const fs=require('fs');const data=JSON.parse(fs.readFileSync(0,'utf8'));console.log(data?.data?.token||'');")
if [ -z "${token}" ]; then
  echo "登录失败或未返回 token：" >&2
  echo "${login_resp}" >&2
  exit 1
fi

echo "[2/2] 获取 Cloud Adapter 状态"
status_resp=$(curl -sS -H "Authorization: Bearer ${token}" "${API_BASE}/cloud/status")
printf '%s\n' "${status_resp}"

printf '%s' "${status_resp}" | node -e '
const fs = require("fs");
const raw = fs.readFileSync(0, "utf8");
const body = JSON.parse(raw);
const data = body?.data ?? {};

const readBool = (name) => {
  const value = process.env[name];
  if (value == null || value === "") return null;
  return value === "true";
};

const expectMqttEnabled = readBool("EXPECT_MQTT_ENABLED");
const expectHttpConfigured = readBool("EXPECT_HTTP_CONFIGURED");
const expectCredentialsConfigured = readBool("EXPECT_CREDENTIALS_CONFIGURED");
const requireLastInbound = readBool("REQUIRE_LAST_INBOUND") === true;
const minSubscribedTopics = Number(process.env.MIN_SUBSCRIBED_TOPICS || "0");
const errors = [];

if (expectMqttEnabled !== null && Boolean(data.mqttEnabled) !== expectMqttEnabled) {
  errors.push(`mqttEnabled 期望 ${expectMqttEnabled}，实际 ${data.mqttEnabled}`);
}
if (expectHttpConfigured !== null && Boolean(data.httpConfigured) !== expectHttpConfigured) {
  errors.push(`httpConfigured 期望 ${expectHttpConfigured}，实际 ${data.httpConfigured}`);
}
if (expectCredentialsConfigured !== null && Boolean(data.credentialsConfigured) !== expectCredentialsConfigured) {
  errors.push(`credentialsConfigured 期望 ${expectCredentialsConfigured}，实际 ${data.credentialsConfigured}`);
}
if (!Number.isNaN(minSubscribedTopics) && Number(data.subscribedTopicCount || 0) < minSubscribedTopics) {
  errors.push(`subscribedTopicCount 期望至少 ${minSubscribedTopics}，实际 ${data.subscribedTopicCount || 0}`);
}
if (requireLastInbound && (!data.lastInboundTopic || !data.lastInboundAt)) {
  errors.push("要求存在最后一条入站消息，但 lastInboundTopic/lastInboundAt 缺失");
}

if (errors.length > 0) {
  console.error("Cloud 状态断言失败：");
  for (const error of errors) {
    console.error(`- ${error}`);
  }
  process.exit(1);
}

console.log("Cloud 状态断言通过。");
'
