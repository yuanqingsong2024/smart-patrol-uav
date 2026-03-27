#!/usr/bin/env bash
set -euo pipefail

# Dock 状态同步联调脚本
# 使用方式：
#   BASE_URL=http://localhost:8080 USERNAME=admin PASSWORD=admin123 DOCK_CODE=DOCK-001 bash scripts/dock-sync-smoke.sh

BASE_URL="${BASE_URL:-http://localhost:8080}"
API_BASE="${API_BASE:-${BASE_URL%/}/api}"
USERNAME="${USERNAME:-admin}"
PASSWORD="${PASSWORD:-admin123}"
DOCK_CODE="${DOCK_CODE:-DOCK-001}"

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

echo "[2/3] 同步 Dock 状态"
sync_payload=$(cat <<EOF
{"code":"${DOCK_CODE}","name":"联调机库","status":"ONLINE","location":"20.00,30.00"}
EOF
)
sync_resp=$(curl -sS -X POST "${API_BASE}/docks/sync" -H "Content-Type: application/json" "${auth_header[@]}" -d "${sync_payload}")
dock_id=$(printf '%s' "${sync_resp}" | node -e "const fs=require('fs');const data=JSON.parse(fs.readFileSync(0,'utf8'));console.log(data?.data?.id||'');")
if [ -z "${dock_id}" ]; then
  echo "同步失败：" >&2
  echo "${sync_resp}" >&2
  exit 1
fi
echo "同步成功，dockId=${dock_id}"

echo "[3/3] 查询 Dock 列表"
curl -sS "${API_BASE}/docks" "${auth_header[@]}"
