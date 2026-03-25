#!/usr/bin/env bash
set -euo pipefail

# 非真机任务指令闭环联调脚本：创建主流程任务 → 下发指令 → 回执 → 拉取审计
# 使用方式：
#   BASE_URL=http://localhost:18080 SMOKE_USERNAME=superadmin SMOKE_PASSWORD=admin123 COMMAND=pause bash scripts/task-command-e2e-smoke.sh

BASE_URL="${BASE_URL:-http://localhost:18080}"
API_BASE="${API_BASE:-${BASE_URL%/}/api}"
SMOKE_USERNAME="${SMOKE_USERNAME:-superadmin}"
SMOKE_PASSWORD="${SMOKE_PASSWORD:-admin123}"
COMMAND="${COMMAND:-pause}"
ACK_STATUS="${ACK_STATUS:-SUCCESS}"
ACK_MESSAGE="${ACK_MESSAGE:-smoke ack}"

require_cmd() {
  if ! command -v "$1" >/dev/null 2>&1; then
    echo "缺少依赖命令: $1" >&2
    exit 1
  fi
}

require_cmd curl
require_cmd node

echo "[1/6] 运行主流程联调脚本创建任务"
api_output=$(BASE_URL="$BASE_URL" API_BASE="$API_BASE" SMOKE_USERNAME="$SMOKE_USERNAME" SMOKE_PASSWORD="$SMOKE_PASSWORD" bash scripts/api-smoke.sh)
printf '%s\n' "$api_output"
task_id=$(printf '%s\n' "$api_output" | node -e "const fs=require('fs');const text=fs.readFileSync(0,'utf8');const match=text.match(/任务启动成功，ID=(\d+)/);console.log(match?.[1]||'');")
if [ -z "$task_id" ]; then
  echo "未能从 api-smoke 输出中提取 taskId" >&2
  exit 1
fi

echo "[2/6] 登录获取 token"
login_payload=$(cat <<EOF
{"username":"${SMOKE_USERNAME}","password":"${SMOKE_PASSWORD}"}
EOF
)
login_resp=$(curl -sS -X POST "${API_BASE}/auth/login" -H "Content-Type: application/json" -d "${login_payload}")
token=$(printf '%s' "${login_resp}" | node -e "const fs=require('fs');const data=JSON.parse(fs.readFileSync(0,'utf8'));console.log(data?.data?.token||'');")
if [ -z "$token" ]; then
  echo "登录失败或未返回 token：" >&2
  echo "$login_resp" >&2
  exit 1
fi
auth_header=("-H" "Authorization: Bearer ${token}")

echo "[3/6] 下发任务指令：${COMMAND}"
control_payload=$(cat <<EOF
{"command":"${COMMAND}","note":"smoke command"}
EOF
)
control_resp=$(curl -sS -X POST "${API_BASE}/tasks/${task_id}/control" -H "Content-Type: application/json" "${auth_header[@]}" -d "${control_payload}")
printf '%s\n' "$control_resp"
command_id=$(printf '%s' "$control_resp" | node -e "const fs=require('fs');const data=JSON.parse(fs.readFileSync(0,'utf8'));console.log(data?.data?.commandId||'');")
if [ -z "$command_id" ]; then
  echo "下发指令失败" >&2
  exit 1
fi

echo "[4/6] 回执任务指令"
ack_payload=$(cat <<EOF
{"commandId":"${command_id}","status":"${ACK_STATUS}","message":"${ACK_MESSAGE}"}
EOF
)
ack_resp=$(curl -sS -X POST "${API_BASE}/tasks/${task_id}/control/ack" -H "Content-Type: application/json" "${auth_header[@]}" -d "${ack_payload}")
printf '%s\n' "$ack_resp"
ack_status=$(printf '%s' "$ack_resp" | node -e "const fs=require('fs');const data=JSON.parse(fs.readFileSync(0,'utf8'));console.log(data?.data?.status||'');")
if [ -z "$ack_status" ]; then
  echo "任务指令回执失败" >&2
  exit 1
fi

echo "[5/6] 拉取任务指令审计"
commands_resp=$(curl -sS "${API_BASE}/tasks/${task_id}/commands" "${auth_header[@]}")
printf '%s\n' "$commands_resp"
printf '%s' "$commands_resp" | node -e '
const fs = require("fs");
const body = JSON.parse(fs.readFileSync(0, "utf8"));
const items = body?.data ?? [];
if (!Array.isArray(items) || items.length === 0) {
  console.error("未查询到任务指令审计记录");
  process.exit(1);
}
const latest = items[0];
if (!latest?.command || !latest?.status) {
  console.error("任务指令审计记录缺少 command/status");
  process.exit(1);
}
console.log(`最新指令审计：command=${latest.command}, status=${latest.status}`);
'

echo "[6/6] 拉取任务状态审计"
status_resp=$(curl -sS "${API_BASE}/tasks/${task_id}/status/audits" "${auth_header[@]}")
printf '%s\n' "$status_resp"
printf '%s' "$status_resp" | node -e '
const fs = require("fs");
const body = JSON.parse(fs.readFileSync(0, "utf8"));
const items = body?.data ?? [];
if (!Array.isArray(items) || items.length === 0) {
  console.error("未查询到任务状态审计记录");
  process.exit(1);
}
const latest = items[0];
if (!latest?.action || !latest?.afterStatus) {
  console.error("任务状态审计记录缺少 action/afterStatus");
  process.exit(1);
}
console.log(`最新状态审计：action=${latest.action}, afterStatus=${latest.afterStatus}`);
'

echo "非真机任务指令闭环联调完成。taskId=${task_id}, commandId=${command_id}, ackStatus=${ack_status}"
