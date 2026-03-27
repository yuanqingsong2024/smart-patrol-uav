#!/usr/bin/env bash
set -euo pipefail

# WS 权限校验联调脚本
# 使用方式：
#   WS_URL=ws://localhost:8080/ws/tasks TOKEN=*** node scripts/ws-auth-smoke.mjs

WS_URL="${WS_URL:-${WS_BASE_URL:-ws://localhost:8080/ws/tasks}}"
TOKEN="${TOKEN:-}"

export WS_URL
export TOKEN
node "$(dirname "$0")/ws-auth-smoke.mjs"
