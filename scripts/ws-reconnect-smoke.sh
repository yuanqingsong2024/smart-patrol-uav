#!/usr/bin/env bash
set -euo pipefail

# WS 断线重连验证脚本
# 使用方式：
#   WS_URL=ws://localhost:8080/ws/tasks TOKEN=*** node scripts/ws-reconnect-smoke.mjs

WS_URL="${WS_URL:-${WS_BASE_URL:-ws://localhost:8080/ws/tasks}}"
TOKEN="${TOKEN:-}"

export WS_URL
export TOKEN
node "$(dirname "$0")/ws-reconnect-smoke.mjs"
