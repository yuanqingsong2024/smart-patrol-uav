# 非真机任务指令闭环联调脚本：创建主流程任务 → 下发指令 → 回执 → 拉取审计
# 使用方式：
#   $env:BASE_URL="http://localhost:18080"; $env:SMOKE_USERNAME="superadmin"; $env:SMOKE_PASSWORD="admin123"; $env:COMMAND="pause"; powershell -ExecutionPolicy Bypass -File scripts/task-command-e2e-smoke.ps1

$BaseUrl = $env:BASE_URL
if ([string]::IsNullOrWhiteSpace($BaseUrl)) {
  $BaseUrl = "http://localhost:18080"
}
$ApiBase = $env:API_BASE
if ([string]::IsNullOrWhiteSpace($ApiBase)) {
  $ApiBase = $BaseUrl.TrimEnd('/') + "/api"
}
$Username = $env:SMOKE_USERNAME
if ([string]::IsNullOrWhiteSpace($Username)) {
  $Username = "superadmin"
}
$Password = $env:SMOKE_PASSWORD
if ([string]::IsNullOrWhiteSpace($Password)) {
  $Password = "admin123"
}
$Command = $env:COMMAND
if ([string]::IsNullOrWhiteSpace($Command)) {
  $Command = "pause"
}
$AckStatus = $env:ACK_STATUS
if ([string]::IsNullOrWhiteSpace($AckStatus)) {
  $AckStatus = "SUCCESS"
}
$AckMessage = $env:ACK_MESSAGE
if ([string]::IsNullOrWhiteSpace($AckMessage)) {
  $AckMessage = "smoke ack"
}

Write-Host "[1/6] 运行主流程联调脚本创建任务"
$apiOutput = & powershell -NoProfile -ExecutionPolicy Bypass -File "$PSScriptRoot\api-smoke.ps1" 2>&1 | Out-String
$apiOutput.TrimEnd() | Write-Host
$taskIdMatch = [regex]::Match($apiOutput, '任务启动成功，ID=(\d+)')
if (-not $taskIdMatch.Success) {
  Write-Error "未能从 api-smoke 输出中提取 taskId"
  exit 1
}
$taskId = $taskIdMatch.Groups[1].Value

Write-Host "[2/6] 登录获取 token"
$loginPayload = @{ username = $Username; password = $Password } | ConvertTo-Json -Compress
$loginResp = Invoke-RestMethod -Method Post -Uri "$ApiBase/auth/login" -ContentType "application/json" -Body $loginPayload
$token = $loginResp.data.token
if ([string]::IsNullOrWhiteSpace($token)) {
  Write-Error "登录失败或未返回 token。"
  exit 1
}
$headers = @{ Authorization = "Bearer $token" }

Write-Host "[3/6] 下发任务指令：$Command"
$controlPayload = @{ command = $Command; note = "smoke command" } | ConvertTo-Json
$controlResp = Invoke-RestMethod -Method Post -Uri "$ApiBase/tasks/$taskId/control" -Headers $headers -ContentType "application/json" -Body $controlPayload
$controlResp | ConvertTo-Json -Depth 10
$commandId = $controlResp.data.commandId
if ([string]::IsNullOrWhiteSpace($commandId)) {
  Write-Error "下发指令失败。"
  exit 1
}

Write-Host "[4/6] 回执任务指令"
$ackPayload = @{ commandId = $commandId; status = $AckStatus; message = $AckMessage } | ConvertTo-Json
$ackResp = Invoke-RestMethod -Method Post -Uri "$ApiBase/tasks/$taskId/control/ack" -Headers $headers -ContentType "application/json" -Body $ackPayload
$ackResp | ConvertTo-Json -Depth 10
if ([string]::IsNullOrWhiteSpace($ackResp.data.status)) {
  Write-Error "任务指令回执失败。"
  exit 1
}

Write-Host "[5/6] 拉取任务指令审计"
$commandsResp = Invoke-RestMethod -Method Get -Uri "$ApiBase/tasks/$taskId/commands" -Headers $headers
$commandsResp | ConvertTo-Json -Depth 10
$commands = @($commandsResp.data)
if ($commands.Count -eq 0) {
  Write-Error "未查询到任务指令审计记录。"
  exit 1
}
$latestCommand = $commands[0]
if ([string]::IsNullOrWhiteSpace($latestCommand.command) -or [string]::IsNullOrWhiteSpace($latestCommand.status)) {
  Write-Error "任务指令审计记录缺少 command/status。"
  exit 1
}
Write-Host "最新指令审计：command=$($latestCommand.command), status=$($latestCommand.status)"

Write-Host "[6/6] 拉取任务状态审计"
$statusResp = Invoke-RestMethod -Method Get -Uri "$ApiBase/tasks/$taskId/status/audits" -Headers $headers
$statusResp | ConvertTo-Json -Depth 10
$statusAudits = @($statusResp.data)
if ($statusAudits.Count -eq 0) {
  Write-Error "未查询到任务状态审计记录。"
  exit 1
}
$latestStatus = $statusAudits[0]
if ([string]::IsNullOrWhiteSpace($latestStatus.action) -or [string]::IsNullOrWhiteSpace($latestStatus.afterStatus)) {
  Write-Error "任务状态审计记录缺少 action/afterStatus。"
  exit 1
}
Write-Host "最新状态审计：action=$($latestStatus.action), afterStatus=$($latestStatus.afterStatus)"

Write-Host "非真机任务指令闭环联调完成。taskId=$taskId, commandId=$commandId, ackStatus=$($ackResp.data.status)"
