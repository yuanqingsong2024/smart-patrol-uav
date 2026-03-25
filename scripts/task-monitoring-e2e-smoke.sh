#!/usr/bin/env bash
set -euo pipefail

# 非真机监控联动联调脚本：创建任务 → 写入遥测 → 上报流心跳 → 上报任务状态 → 校验轨迹/回放/流统计/WS
# 使用方式：
#   BASE_URL=http://localhost:18080 SMOKE_USERNAME=superadmin SMOKE_PASSWORD=admin123 bash scripts/task-monitoring-e2e-smoke.sh

BASE_URL="${BASE_URL:-http://localhost:18080}"
API_BASE="${API_BASE:-${BASE_URL%/}/api}"
SMOKE_USERNAME="${SMOKE_USERNAME:-superadmin}"
SMOKE_PASSWORD="${SMOKE_PASSWORD:-admin123}"
WS_BASE_URL="${WS_BASE_URL:-ws://localhost:18080}"

require_cmd() {
  if ! command -v "$1" >/dev/null 2>&1; then
    echo "缺少依赖命令: $1" >&2
    exit 1
  fi
}

require_cmd curl
require_cmd node

echo "[1/8] 运行主流程联调脚本创建任务"
api_output=$(BASE_URL="$BASE_URL" API_BASE="$API_BASE" SMOKE_USERNAME="$SMOKE_USERNAME" SMOKE_PASSWORD="$SMOKE_PASSWORD" bash scripts/api-smoke.sh)
printf '%s\n' "$api_output"
task_id=$(printf '%s\n' "$api_output" | node -e "const fs=require('fs');const text=fs.readFileSync(0,'utf8');const match=text.match(/任务启动成功，ID=(\d+)/);console.log(match?.[1]||'');")
token=$(printf '%s\n' "$api_output" | node -e "const fs=require('fs');const text=fs.readFileSync(0,'utf8');const match=text.match(/token=([^\s]+)/);console.log(match?.[1]||'');")
if [ -z "$task_id" ] || [ -z "$token" ]; then
  echo "未能从 api-smoke 输出中提取 taskId 或 WS token" >&2
  exit 1
fi

echo "[2/8] 登录获取 API token"
login_payload=$(cat <<EOF
{"username":"${SMOKE_USERNAME}","password":"${SMOKE_PASSWORD}"}
EOF
)
login_resp=$(curl -sS -X POST "${API_BASE}/auth/login" -H "Content-Type: application/json" -d "${login_payload}")
api_token=$(printf '%s' "$login_resp" | node -e "const fs=require('fs');const data=JSON.parse(fs.readFileSync(0,'utf8'));console.log(data?.data?.token||'');")
if [ -z "$api_token" ]; then
  echo "登录失败或未返回 API token" >&2
  exit 1
fi
auth_header=("-H" "Authorization: Bearer ${api_token}")

echo "[3/8] 写入两条遥测数据"
for idx in 1 2; do
  latitude=$(node -e "console.log((31.2304 + ${idx} * 0.0001).toFixed(6))")
  longitude=$(node -e "console.log((121.4737 + ${idx} * 0.0001).toFixed(6))")
  battery=$((90 - idx))
  telemetry_payload=$(cat <<EOF
{"deviceId":1,"latitude":${latitude},"longitude":${longitude},"altitude":120,"batteryLevel":${battery}}
EOF
)
  telemetry_resp=$(curl -sS -X POST "${API_BASE}/tasks/${task_id}/telemetry" -H "Content-Type: application/json" "${auth_header[@]}" -d "$telemetry_payload")
  printf '%s\n' "$telemetry_resp"
done

echo "[4/8] 上报流心跳"
for stream_type in uav airport; do
  hb_payload=$(cat <<EOF
{"type":"${stream_type}","latencyMs":180,"stutter":false}
EOF
)
  hb_resp=$(curl -sS -X POST "${API_BASE}/tasks/${task_id}/streams/heartbeat" -H "Content-Type: application/json" "${auth_header[@]}" -d "$hb_payload")
  printf '%s\n' "$hb_resp"
done

echo "[5/8] 上报任务状态"
status_payload=$(cat <<EOF
{"source":"SMOKE","sourceStatus":"RUNNING","stage":"IN_PROGRESS","message":"monitor smoke running"}
EOF
)
status_report_resp=$(curl -sS -X POST "${API_BASE}/tasks/${task_id}/status/report" -H "Content-Type: application/json" "${auth_header[@]}" -d "$status_payload")
printf '%s\n' "$status_report_resp"

echo "[6/8] 校验轨迹、回放、流统计与最新遥测"
latest_resp=$(curl -sS "${API_BASE}/tasks/${task_id}/telemetry/latest" "${auth_header[@]}")
track_resp=$(curl -sS "${API_BASE}/tasks/${task_id}/track" "${auth_header[@]}")
replay_resp=$(curl -sS "${API_BASE}/tasks/${task_id}/replay" "${auth_header[@]}")
stats_resp=$(curl -sS "${API_BASE}/tasks/${task_id}/streams/stats" "${auth_header[@]}")
printf '%s\n' "$latest_resp"
printf '%s\n' "$track_resp"
printf '%s\n' "$replay_resp"
printf '%s\n' "$stats_resp"
printf '%s' "$latest_resp" | node -e '
const fs = require("fs");
const body = JSON.parse(fs.readFileSync(0, "utf8"));
if (!body?.data?.taskId) {
  console.error("最新遥测为空");
  process.exit(1);
}
console.log(`最新遥测 battery=${body.data.batteryLevel}`);
'
printf '%s' "$track_resp" | node -e '
const fs = require("fs");
const body = JSON.parse(fs.readFileSync(0, "utf8"));
if (!body?.data || Number(body.data.returnedPoints || 0) < 2) {
  console.error("轨迹点数量不足");
  process.exit(1);
}
console.log(`轨迹 returnedPoints=${body.data.returnedPoints}`);
'
printf '%s' "$replay_resp" | node -e '
const fs = require("fs");
const body = JSON.parse(fs.readFileSync(0, "utf8"));
if (!body?.data || Number(body.data.returnedPoints || 0) < 1) {
  console.error("回放点数量不足");
  process.exit(1);
}
console.log(`回放 returnedPoints=${body.data.returnedPoints}`);
'
printf '%s' "$stats_resp" | node -e '
const fs = require("fs");
const body = JSON.parse(fs.readFileSync(0, "utf8"));
const items = body?.data ?? [];
if (!Array.isArray(items) || items.length < 2) {
  console.error("流统计数量不足");
  process.exit(1);
}
const missingLive = items.filter(item => !item.type || item.heartbeatCount < 1);
if (missingLive.length > 0) {
  console.error("存在未完成心跳统计的流类型");
  process.exit(1);
}
console.log(`流统计类型=${items.map(item => `${item.type}:${item.heartbeatCount}`).join(",")}`);
'

echo "[7/8] 校验 WS 鉴权"
TOKEN="$token" WS_URL="${WS_BASE_URL%/}/ws/tasks" bash scripts/ws-auth-smoke.sh

echo "[8/8] 校验 WS 重连"
TOKEN="$token" WS_URL="${WS_BASE_URL%/}/ws/tasks" WS_MAX_RETRIES=2 WS_RETRY_DELAY_MS=300 bash scripts/ws-reconnect-smoke.sh

echo "非真机监控联动联调完成。taskId=${task_id}"
