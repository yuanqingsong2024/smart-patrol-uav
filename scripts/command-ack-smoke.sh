#!/usr/bin/env bash
set -euo pipefail

# 任务指令回执联调脚本：下发指令 → 回执
# 使用方式：
#   BASE_URL=http://localhost:8080 USERNAME=admin PASSWORD=admin123 TASK_ID=1 COMMAND=pause bash scripts/command-ack-smoke.sh

BASE_URL="${BASE_URL:-http://localhost:8080}"
API_BASE="${API_BASE:-${BASE_URL%/}/api}"
USERNAME="${USERNAME:-admin}"
PASSWORD="${PASSWORD:-admin123}"
TASK_ID="${TASK_ID:-}"
COMMAND="${COMMAND:-pause}"

if [ -z "${TASK_ID}" ]; then
  echo "必须设置 TASK_ID" >&2
  exit 1
fi

require_cmd() {
  if ! command -v "$1" >/dev/null 2>&1; then
    echo "缺少依赖命令: $1" >&2
    exit 1
  fi
}

require_cmd curl
require_cmd node

echo "[1/3] 登录获取 token"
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

echo "[2/3] 下发指令：${COMMAND}"
cmd_payload=$(cat <<EOF
{"command":"${COMMAND}"}
EOF
)
control_resp=$(curl -sS -X POST "${API_BASE}/tasks/${TASK_ID}/control" -H "Content-Type: application/json" "${auth_header[@]}" -d "${cmd_payload}")
command_id=$(printf '%s' "${control_resp}" | node -e "const fs=require('fs');const data=JSON.parse(fs.readFileSync(0,'utf8'));console.log(data?.data?.commandId||'');")
if [ -z "${command_id}" ]; then
  echo "下发指令失败：" >&2
  echo "${control_resp}" >&2
  exit 1
fi
echo "已下发指令，commandId=${command_id}"

echo "[3/3] 回执指令"
ack_payload=$(cat <<EOF
{"commandId":"${command_id}","status":"SUCCESS"}
EOF
)
ack_resp=$(curl -sS -X POST "${API_BASE}/tasks/${TASK_ID}/control/ack" -H "Content-Type: application/json" "${auth_header[@]}" -d "${ack_payload}")
ack_status=$(printf '%s' "${ack_resp}" | node -e "const fs=require('fs');const data=JSON.parse(fs.readFileSync(0,'utf8'));console.log(data?.data?.status||'');")
if [ -z "${ack_status}" ]; then
  echo "回执失败：" >&2
  echo "${ack_resp}" >&2
  exit 1
fi
echo "回执成功：${ack_status}"
