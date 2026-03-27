# 任务指令回执联调脚本：下发指令 → 回执
# 使用方式：
#   $env:BASE_URL="http://localhost:8080"; $env:USERNAME="admin"; $env:PASSWORD="admin123"; $env:TASK_ID="1"; $env:COMMAND="pause"; powershell -ExecutionPolicy Bypass -File scripts/command-ack-smoke.ps1

$BaseUrl = $env:BASE_URL
if ([string]::IsNullOrWhiteSpace($BaseUrl)) {
  $BaseUrl = "http://localhost:8080"
}
$ApiBase = $env:API_BASE
if ([string]::IsNullOrWhiteSpace($ApiBase)) {
  $ApiBase = $BaseUrl.TrimEnd('/') + "/api"
}
$Username = $env:USERNAME
if ([string]::IsNullOrWhiteSpace($Username)) {
  $Username = "admin"
}
$Password = $env:PASSWORD
if ([string]::IsNullOrWhiteSpace($Password)) {
  $Password = "admin123"
}
$TaskId = $env:TASK_ID
if ([string]::IsNullOrWhiteSpace($TaskId)) {
  Write-Error "必须设置 TASK_ID"
  exit 1
}
$Command = $env:COMMAND
if ([string]::IsNullOrWhiteSpace($Command)) {
  $Command = "pause"
}

Write-Host "[1/3] 登录获取 token"
$loginPayload = @{ username = $Username; password = $Password } | ConvertTo-Json
$loginResp = Invoke-RestMethod -Method Post -Uri "$ApiBase/auth/login" -ContentType "application/json" -Body $loginPayload
$token = $loginResp.data.token
if ([string]::IsNullOrWhiteSpace($token)) {
  Write-Error "登录失败或未返回 token。"
  exit 1
}
$headers = @{ Authorization = "Bearer $token" }

Write-Host "[2/3] 下发指令：$Command"
$cmdPayload = @{ command = $Command } | ConvertTo-Json
$controlResp = Invoke-RestMethod -Method Post -Uri "$ApiBase/tasks/$TaskId/control" -Headers $headers -ContentType "application/json" -Body $cmdPayload
$commandId = $controlResp.data.commandId
if ([string]::IsNullOrWhiteSpace($commandId)) {
  Write-Error "下发指令失败。"
  exit 1
}
Write-Host "已下发指令，commandId=$commandId"

Write-Host "[3/3] 回执指令"
$ackPayload = @{ commandId = $commandId; status = "SUCCESS" } | ConvertTo-Json
$ackResp = Invoke-RestMethod -Method Post -Uri "$ApiBase/tasks/$TaskId/control/ack" -Headers $headers -ContentType "application/json" -Body $ackPayload
if (-not $ackResp.data.status) {
  Write-Error "回执失败。"
  exit 1
}
Write-Host "回执成功：$($ackResp.data.status)"
