#!/usr/bin/env bash
set -euo pipefail

# DJI Cloud / MQTT / Dock P0 真实联调留证脚本
# 使用方式：
#   BASE_URL=http://localhost:18080 \
#   SMOKE_USERNAME=superadmin \
#   SMOKE_PASSWORD=admin123 \
#   GATEWAY_SN=DOCK-001 \
#   DOCK_KEYWORD=DOCK-001 \
#   MIN_SUBSCRIBED_TOPICS=1 \
#   REQUIRE_LAST_INBOUND=true \
#   bash scripts/dji-p0-live-smoke.sh

BASE_URL="${BASE_URL:-http://localhost:18080}"
API_BASE="${API_BASE:-${BASE_URL%/}/api}"
SMOKE_USERNAME="${SMOKE_USERNAME:-superadmin}"
SMOKE_PASSWORD="${SMOKE_PASSWORD:-admin123}"
GATEWAY_SN="${GATEWAY_SN:-}"
DOCK_KEYWORD="${DOCK_KEYWORD:-${GATEWAY_SN}}"
MQTT_EVENT_LIMIT="${MQTT_EVENT_LIMIT:-5}"
EXPECT_MQTT_ENABLED="${EXPECT_MQTT_ENABLED:-true}"
EXPECT_HTTP_CONFIGURED="${EXPECT_HTTP_CONFIGURED:-true}"
EXPECT_CREDENTIALS_CONFIGURED="${EXPECT_CREDENTIALS_CONFIGURED:-true}"
MIN_SUBSCRIBED_TOPICS="${MIN_SUBSCRIBED_TOPICS:-1}"
REQUIRE_LAST_INBOUND="${REQUIRE_LAST_INBOUND:-true}"

require_cmd() {
  if ! command -v "$1" >/dev/null 2>&1; then
    echo "缺少依赖命令: $1" >&2
    exit 1
  fi
}

require_cmd curl
require_cmd node

echo "[1/4] 登录获取 token"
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

auth_header=("-H" "Authorization: Bearer ${token}")

echo "[2/4] Cloud 状态留证"
status_resp=$(curl -sS -H "Authorization: Bearer ${token}" "${API_BASE}/cloud/status")
printf '%s\n' "${status_resp}"
printf '%s' "${status_resp}" | node -e '
const fs = require("fs");
const body = JSON.parse(fs.readFileSync(0, "utf8"));
const data = body?.data ?? {};
const expectedBooleans = {
  EXPECT_MQTT_ENABLED: "mqttEnabled",
  EXPECT_HTTP_CONFIGURED: "httpConfigured",
  EXPECT_CREDENTIALS_CONFIGURED: "credentialsConfigured"
};
const errors = [];
for (const [envName, field] of Object.entries(expectedBooleans)) {
  const raw = process.env[envName];
  if (raw == null || raw === "") continue;
  const expected = raw === "true";
  if (Boolean(data[field]) !== expected) {
    errors.push(`${field} 期望 ${expected}，实际 ${data[field]}`);
  }
}
const minSubscribedTopics = Number(process.env.MIN_SUBSCRIBED_TOPICS || "0");
if (Number(data.subscribedTopicCount || 0) < minSubscribedTopics) {
  errors.push(`subscribedTopicCount 期望至少 ${minSubscribedTopics}，实际 ${data.subscribedTopicCount || 0}`);
}
const requireLastInbound = (process.env.REQUIRE_LAST_INBOUND || "false") === "true";
if (requireLastInbound && (!data.lastInboundTopic || !data.lastInboundAt)) {
  errors.push("要求存在最后一条入站消息，但 lastInboundTopic/lastInboundAt 缺失");
}
if (errors.length > 0) {
  console.error("Cloud 状态断言失败：");
  for (const error of errors) console.error(`- ${error}`);
  process.exit(1);
}
console.log("Cloud 状态断言通过。");
'

echo "[3/4] 最近 MQTT 事件留证"
events_url="${API_BASE}/mqtt/property/events?limit=${MQTT_EVENT_LIMIT}"
if [ -n "${GATEWAY_SN}" ]; then
  events_url="${events_url}&gatewaySn=${GATEWAY_SN}"
fi
events_resp=$(curl -sS "${events_url}" "${auth_header[@]}")
printf '%s\n' "${events_resp}"
printf '%s' "${events_resp}" | node -e '
const fs = require("fs");
const body = JSON.parse(fs.readFileSync(0, "utf8"));
const items = body?.data ?? [];
if (!Array.isArray(items) || items.length === 0) {
  console.error("未查询到 MQTT 事件，无法形成真实联调留证。");
  process.exit(1);
}
console.log(`已获取 ${items.length} 条 MQTT 事件。`);
'

echo "[4/4] Dock 列表留证"
docks_url="${API_BASE}/docks"
if [ -n "${DOCK_KEYWORD}" ]; then
  docks_url="${docks_url}?keyword=${DOCK_KEYWORD}"
fi
docks_resp=$(curl -sS "${docks_url}" "${auth_header[@]}")
printf '%s\n' "${docks_resp}"
printf '%s' "${docks_resp}" | node -e '
const fs = require("fs");
const body = JSON.parse(fs.readFileSync(0, "utf8"));
const items = body?.data ?? [];
if (!Array.isArray(items) || items.length === 0) {
  console.error("未查询到 Dock 记录，无法形成 Dock 状态留证。");
  process.exit(1);
}
const onlineCount = items.filter(item => item?.status === "ONLINE").length;
console.log(`已获取 ${items.length} 条 Dock 记录，其中 ONLINE=${onlineCount}。`);
'

echo "DJI P0 真实联调留证完成。"
