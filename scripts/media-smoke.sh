#!/usr/bin/env bash
set -euo pipefail

# 媒体上传闭环联调脚本：上传 → 回调 → 预览 → 删除
# 使用方式：
#   BASE_URL=http://localhost:8080 USERNAME=admin PASSWORD=admin123 MEDIA_CALLBACK_SECRET=*** bash scripts/media-smoke.sh

BASE_URL="${BASE_URL:-http://localhost:8080}"
API_BASE="${API_BASE:-${BASE_URL%/}/api}"
USERNAME="${USERNAME:-admin}"
PASSWORD="${PASSWORD:-admin123}"
MEDIA_CALLBACK_SECRET="${MEDIA_CALLBACK_SECRET:-${CALLBACK_SECRET:-}}"

require_cmd() {
  if ! command -v "$1" >/dev/null 2>&1; then
    echo "缺少依赖命令: $1" >&2
    exit 1
  fi
}

require_cmd curl
require_cmd node
require_cmd mktemp

echo "[1/6] 登录获取 token"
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

tmp_file=$(mktemp)
echo "demo media" > "${tmp_file}"
file_size=$(wc -c < "${tmp_file}" | tr -d ' ')

echo "[2/6] 获取上传凭证"
cred_payload=$(cat <<EOF
{"fileName":"demo.txt","size":${file_size},"contentType":"text/plain","mediaType":"VIDEO"}
EOF
)
cred_resp=$(curl -sS -X POST "${API_BASE}/media/upload/credentials" -H "Content-Type: application/json" "${auth_header[@]}" -d "${cred_payload}")
upload_id=$(printf '%s' "${cred_resp}" | node -e "const fs=require('fs');const data=JSON.parse(fs.readFileSync(0,'utf8'));console.log(data?.data?.uploadId||'');")
signature=$(printf '%s' "${cred_resp}" | node -e "const fs=require('fs');const data=JSON.parse(fs.readFileSync(0,'utf8'));console.log(data?.data?.signature||'');")
media_id=$(printf '%s' "${cred_resp}" | node -e "const fs=require('fs');const data=JSON.parse(fs.readFileSync(0,'utf8'));console.log(data?.data?.mediaId||'');")
object_key=$(printf '%s' "${cred_resp}" | node -e "const fs=require('fs');const data=JSON.parse(fs.readFileSync(0,'utf8'));console.log(data?.data?.objectKey||'');")
if [ -z "${upload_id}" ] || [ -z "${media_id}" ]; then
  echo "获取上传凭证失败：" >&2
  echo "${cred_resp}" >&2
  exit 1
fi

echo "[3/6] 上传文件"
upload_resp=$(curl -sS -X POST "${API_BASE}/media/upload" "${auth_header[@]}" \
  -F "file=@${tmp_file}" \
  -F "uploadId=${upload_id}" \
  -F "signature=${signature}")
upload_status=$(printf '%s' "${upload_resp}" | node -e "const fs=require('fs');const data=JSON.parse(fs.readFileSync(0,'utf8'));console.log(data?.data?.status||'');")
if [ -z "${upload_status}" ]; then
  echo "上传失败：" >&2
  echo "${upload_resp}" >&2
  exit 1
fi

echo "[4/6] 上传回调"
callback_payload=""
if [ -n "${MEDIA_CALLBACK_SECRET}" ]; then
  timestamp=$(date +%s)
  nonce="nonce-$(date +%s%N)"
  signature_cb=$(node -e "const crypto=require('crypto');const secret=process.env.SEC;const payload=process.env.PAYLOAD;const h=crypto.createHmac('sha256',secret).update(payload).digest('base64').replace(/\+/g,'-').replace(/\//g,'_').replace(/=+$/,'');console.log(h);" \
    SEC="${MEDIA_CALLBACK_SECRET}" \
    PAYLOAD="${upload_id}:${object_key}:${timestamp}:${nonce}")
  callback_payload=$(cat <<EOF
{"uploadId":"${upload_id}","objectKey":"${object_key}","fileName":"demo.txt","size":${file_size},"contentType":"text/plain","status":"OK","timestamp":${timestamp},"nonce":"${nonce}","signature":"${signature_cb}"}
EOF
)
  callback_resp=$(curl -sS -X POST "${API_BASE}/media/upload/callback" -H "Content-Type: application/json" "${auth_header[@]}" -d "${callback_payload}")
  callback_status=$(printf '%s' "${callback_resp}" | node -e "const fs=require('fs');const data=JSON.parse(fs.readFileSync(0,'utf8'));console.log(data?.data?.status||'');")
  if [ -z "${callback_status}" ]; then
    echo "回调失败：" >&2
    echo "${callback_resp}" >&2
    exit 1
  fi
else
  echo "未设置 MEDIA_CALLBACK_SECRET，跳过回调步骤。"
fi

echo "[5/6] 获取预览地址"
preview_resp=$(curl -sS -X GET "${API_BASE}/media/${media_id}/preview" "${auth_header[@]}")
preview_url=$(printf '%s' "${preview_resp}" | node -e "const fs=require('fs');const data=JSON.parse(fs.readFileSync(0,'utf8'));console.log(data?.data?.url||'');")
if [ -z "${preview_url}" ]; then
  echo "预览地址获取失败：" >&2
  echo "${preview_resp}" >&2
  exit 1
fi
echo "预览地址：${preview_url}"

echo "[6/6] 删除资源"
delete_resp=$(curl -sS -X DELETE "${API_BASE}/media/${media_id}?purge=false" "${auth_header[@]}")
delete_status=$(printf '%s' "${delete_resp}" | node -e "const fs=require('fs');const data=JSON.parse(fs.readFileSync(0,'utf8'));console.log(data?.data?.status||'');")
if [ -z "${delete_status}" ]; then
  echo "删除失败：" >&2
  echo "${delete_resp}" >&2
  exit 1
fi

rm -f "${tmp_file}"
echo "媒体闭环联调完成。"
