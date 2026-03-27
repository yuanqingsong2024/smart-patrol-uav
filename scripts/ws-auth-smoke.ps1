# WS 权限校验联调脚本
# 使用方式：
#   $env:WS_URL="ws://localhost:8080/ws/tasks"; $env:TOKEN="***"; powershell -ExecutionPolicy Bypass -File scripts/ws-auth-smoke.ps1

$wsUrl = $env:WS_URL
if ([string]::IsNullOrWhiteSpace($wsUrl)) {
  $wsUrl = $env:WS_BASE_URL
}
if ([string]::IsNullOrWhiteSpace($wsUrl)) {
  $wsUrl = "ws://localhost:8080/ws/tasks"
}

$env:WS_URL = $wsUrl
node "$PSScriptRoot\ws-auth-smoke.mjs"
