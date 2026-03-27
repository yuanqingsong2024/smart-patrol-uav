# WS 断线重连验证脚本
# 使用方式：
#   $env:WS_URL="ws://localhost:8080/ws/tasks"; $env:TOKEN="***"; powershell -ExecutionPolicy Bypass -File scripts/ws-reconnect-smoke.ps1

$wsUrl = $env:WS_URL
if ([string]::IsNullOrWhiteSpace($wsUrl)) {
  $wsUrl = $env:WS_BASE_URL
}
if ([string]::IsNullOrWhiteSpace($wsUrl)) {
  $wsUrl = "ws://localhost:8080/ws/tasks"
}

$env:WS_URL = $wsUrl
node "$PSScriptRoot\ws-reconnect-smoke.mjs"
