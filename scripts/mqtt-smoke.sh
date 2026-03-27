#!/usr/bin/env bash
set -euo pipefail

# MQTT 真实链路联调脚本：订阅 → 发布 → 拉取最后消息
# 使用方式：
#   BASE_URL=http://localhost:8080 USERNAME=admin PASSWORD=admin123 TOPIC=smartpatrol/test PAYLOAD=hello bash scripts/mqtt-smoke.sh

BASE_URL="${BASE_URL:-http://localhost:8080}"
API_BASE="${API_BASE:-${BASE_URL%/}/api}"
USERNAME="${USERNAME:-admin}"
PASSWORD="${PASSWORD:-admin123}"
TOPIC="${TOPIC:-smartpatrol/test}"
PAYLOAD="${PAYLOAD:-hello}"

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
{"username":"${USERNAME}","password":"${PASSWORD}"}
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

echo "[2/4] 订阅主题：${TOPIC}"
sub_payload=$(cat <<EOF
{"topic":"${TOPIC}"}
EOF
)
curl -sS -X POST "${API_BASE}/mqtt/client/subscribe" -H "Content-Type: application/json" "${auth_header[@]}" -d "${sub_payload}" >/dev/null

echo "[3/4] 发布消息"
pub_payload=$(cat <<EOF
{"topic":"${TOPIC}","payload":"${PAYLOAD}"}
EOF
)
curl -sS -X POST "${API_BASE}/mqtt/client/publish" -H "Content-Type: application/json" "${auth_header[@]}" -d "${pub_payload}" >/dev/null

sleep 1

echo "[4/4] 拉取最后消息"
curl -sS "${API_BASE}/mqtt/client/last-message?topic=${TOPIC}" "${auth_header[@]}"
