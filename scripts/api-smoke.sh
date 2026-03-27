#!/usr/bin/env bash
set -euo pipefail

# 最小联调脚本：登录 → 设备 → 航线 → 计划 → 任务 → 监控
# 使用方式：
#   BASE_URL=http://localhost:18080 SMOKE_USERNAME=superadmin SMOKE_PASSWORD=admin123 bash scripts/api-smoke.sh

BASE_URL="${BASE_URL:-http://localhost:18080}"
API_BASE="${API_BASE:-${BASE_URL%/}/api}"
SMOKE_USERNAME="${SMOKE_USERNAME:-superadmin}"
SMOKE_PASSWORD="${SMOKE_PASSWORD:-admin123}"

require_cmd() {
  if ! command -v "$1" >/dev/null 2>&1; then
    echo "缺少依赖命令: $1" >&2
    exit 1
  fi
}

require_cmd curl
require_cmd node

echo "[1/7] 登录中: ${API_BASE}/auth/login"
login_payload=$(cat <<EOF
{"username":"${SMOKE_USERNAME}","password":"${SMOKE_PASSWORD}"}
EOF
)
login_resp=$(curl -sS -X POST "${API_BASE}/auth/login" -H "Content-Type: application/json" -d "${login_payload}")
token=$(printf '%s' "${login_resp}" | node -e "const fs=require('fs');const data=JSON.parse(fs.readFileSync(0,'utf8'));console.log(data?.data?.token||'');")
if [ -z "${token}" ]; then
  echo "登录失败或未返回 token。响应如下：" >&2
  echo "${login_resp}" >&2
  exit 1
fi
echo "登录成功，已获取 token。"

auth_header=("-H" "Authorization: Bearer ${token}")

echo "[2/7] 创建设备"
device_sn="SMOKE-$(date +%s)"
device_payload=$(cat <<EOF
{"serialNumber":"${device_sn}","name":"联调设备","status":"ONLINE","batteryLevel":100}
EOF
)
device_resp=$(curl -sS -X POST "${API_BASE}/devices" -H "Content-Type: application/json" "${auth_header[@]}" -d "${device_payload}")
device_id=$(printf '%s' "${device_resp}" | node -e "const fs=require('fs');const data=JSON.parse(fs.readFileSync(0,'utf8'));console.log(data?.data?.id||'');")
if [ -z "${device_id}" ]; then
  echo "创建设备失败。响应如下：" >&2
  echo "${device_resp}" >&2
  exit 1
fi
echo "设备创建成功，ID=${device_id}"

echo "[3/7] 创建航线"
route_payload=$(cat <<EOF
{"name":"联调航线","type":"AUTO","projectId":null,"description":"联调脚本自动生成"}
EOF
)
route_resp=$(curl -sS -X POST "${API_BASE}/routes" -H "Content-Type: application/json" "${auth_header[@]}" -d "${route_payload}")
route_id=$(printf '%s' "${route_resp}" | node -e "const fs=require('fs');const data=JSON.parse(fs.readFileSync(0,'utf8'));console.log(data?.data?.id||'');")
if [ -z "${route_id}" ]; then
  echo "创建航线失败。响应如下：" >&2
  echo "${route_resp}" >&2
  exit 1
fi
echo "航线创建成功，ID=${route_id}"

echo "[4/7] 创建计划"
plan_payload=$(cat <<EOF
{"name":"联调计划","deviceId":${device_id},"routeId":${route_id},"description":"联调脚本自动生成"}
EOF
)
plan_resp=$(curl -sS -X POST "${API_BASE}/plans" -H "Content-Type: application/json" "${auth_header[@]}" -d "${plan_payload}")
plan_id=$(printf '%s' "${plan_resp}" | node -e "const fs=require('fs');const data=JSON.parse(fs.readFileSync(0,'utf8'));console.log(data?.data?.id||'');")
if [ -z "${plan_id}" ]; then
  echo "创建计划失败。响应如下：" >&2
  echo "${plan_resp}" >&2
  exit 1
fi
echo "计划创建成功，ID=${plan_id}"

echo "[5/7] 提交并审核计划"
curl -sS -X POST "${API_BASE}/plans/${plan_id}/submit" "${auth_header[@]}" >/dev/null
curl -sS -X POST "${API_BASE}/plans/${plan_id}/approve" "${auth_header[@]}" >/dev/null
echo "计划已提交并审核通过。"

echo "[6/7] 生成任务并启动"
generate_resp=$(curl -sS -X POST "${API_BASE}/plans/${plan_id}/generate" "${auth_header[@]}")
task_list_resp=$(curl -sS -G "${API_BASE}/tasks" "${auth_header[@]}" --data-urlencode "planId=${plan_id}")
task_id=$(printf '%s' "${task_list_resp}" | node -e "const fs=require('fs');const data=JSON.parse(fs.readFileSync(0,'utf8'));const items=data?.data?.items||data?.data||[];console.log(items?.[0]?.id||'');")
if [ -z "${task_id}" ]; then
  echo "未找到生成任务。生成响应：" >&2
  echo "${generate_resp}" >&2
  echo "任务列表响应：" >&2
  echo "${task_list_resp}" >&2
  exit 1
fi
curl -sS -X POST "${API_BASE}/tasks/${task_id}/start" "${auth_header[@]}" >/dev/null
echo "任务启动成功，ID=${task_id}"

echo "[7/7] 拉取任务摘要与 WS 地址"
curl -sS "${API_BASE}/tasks/${task_id}/summary" "${auth_header[@]}" >/dev/null
ws_base="${WS_BASE_URL:-ws://localhost:18080}"
echo "可使用以下 WS 地址验证实时推送："
echo "${ws_base%/}/ws/tasks?token=${token}"
echo "联调完成。"
