# 非真机监控联动联调脚本：创建任务 → 写入遥测 → 上报流心跳 → 上报任务状态 → 校验轨迹/回放/流统计/WS
# 使用方式：
#   $env:BASE_URL="http://localhost:18080"; $env:SMOKE_USERNAME="superadmin"; $env:SMOKE_PASSWORD="admin123"; powershell -ExecutionPolicy Bypass -File scripts/task-monitoring-e2e-smoke.ps1

$BaseUrl = $env:BASE_URL
if ([string]::IsNullOrWhiteSpace($BaseUrl)) { $BaseUrl = "http://localhost:18080" }
$ApiBase = $env:API_BASE
if ([string]::IsNullOrWhiteSpace($ApiBase)) { $ApiBase = $BaseUrl.TrimEnd('/') + "/api" }
$Username = $env:SMOKE_USERNAME
if ([string]::IsNullOrWhiteSpace($Username)) { $Username = "superadmin" }
$Password = $env:SMOKE_PASSWORD
if ([string]::IsNullOrWhiteSpace($Password)) { $Password = "admin123" }
$wsBase = $env:WS_BASE_URL
if ([string]::IsNullOrWhiteSpace($wsBase)) { $wsBase = "ws://localhost:18080" }

Write-Host "[1/8] 运行主流程联调脚本创建任务"
$apiOutput = & powershell -NoProfile -ExecutionPolicy Bypass -File "$PSScriptRoot\api-smoke.ps1" 2>&1 | Out-String
$apiOutput.TrimEnd() | Write-Host
$taskIdMatch = [regex]::Match($apiOutput, '任务启动成功，ID=(\d+)')
$tokenMatch = [regex]::Match($apiOutput, 'token=([^\s]+)')
if (-not $taskIdMatch.Success -or -not $tokenMatch.Success) {
  Write-Error "未能从 api-smoke 输出中提取 taskId 或 WS token"
  exit 1
}
$taskId = $taskIdMatch.Groups[1].Value
$wsToken = $tokenMatch.Groups[1].Value

Write-Host "[2/8] 登录获取 API token"
$loginPayload = @{ username = $Username; password = $Password } | ConvertTo-Json -Compress
$loginResp = Invoke-RestMethod -Method Post -Uri "$ApiBase/auth/login" -ContentType "application/json" -Body $loginPayload
$apiToken = $loginResp.data.token
if ([string]::IsNullOrWhiteSpace($apiToken)) {
  Write-Error "登录失败或未返回 API token。"
  exit 1
}
$headers = @{ Authorization = "Bearer $apiToken" }

Write-Host "[3/8] 写入两条遥测数据"
for ($idx = 1; $idx -le 2; $idx++) {
  $telemetryPayload = @{
    deviceId = 1
    latitude = [double]("{0:F6}" -f (31.2304 + $idx * 0.0001))
    longitude = [double]("{0:F6}" -f (121.4737 + $idx * 0.0001))
    altitude = 120
    batteryLevel = 90 - $idx
  } | ConvertTo-Json
  $telemetryResp = Invoke-RestMethod -Method Post -Uri "$ApiBase/tasks/$taskId/telemetry" -Headers $headers -ContentType "application/json" -Body $telemetryPayload
  $telemetryResp | ConvertTo-Json -Depth 10
}

Write-Host "[4/8] 上报流心跳"
foreach ($streamType in @("uav", "airport")) {
  $hbPayload = @{ type = $streamType; latencyMs = 180; stutter = $false } | ConvertTo-Json
  $hbResp = Invoke-RestMethod -Method Post -Uri "$ApiBase/tasks/$taskId/streams/heartbeat" -Headers $headers -ContentType "application/json" -Body $hbPayload
  $hbResp | ConvertTo-Json -Depth 10
}

Write-Host "[5/8] 上报任务状态"
$statusPayload = @{ source = "SMOKE"; sourceStatus = "RUNNING"; stage = "IN_PROGRESS"; message = "monitor smoke running" } | ConvertTo-Json
$statusResp = Invoke-RestMethod -Method Post -Uri "$ApiBase/tasks/$taskId/status/report" -Headers $headers -ContentType "application/json" -Body $statusPayload
$statusResp | ConvertTo-Json -Depth 10

Write-Host "[6/8] 校验轨迹、回放、流统计与最新遥测"
$latestResp = Invoke-RestMethod -Method Get -Uri "$ApiBase/tasks/$taskId/telemetry/latest" -Headers $headers
$trackResp = Invoke-RestMethod -Method Get -Uri "$ApiBase/tasks/$taskId/track" -Headers $headers
$replayResp = Invoke-RestMethod -Method Get -Uri "$ApiBase/tasks/$taskId/replay" -Headers $headers
$statsResp = Invoke-RestMethod -Method Get -Uri "$ApiBase/tasks/$taskId/streams/stats" -Headers $headers
$latestResp | ConvertTo-Json -Depth 10
$trackResp | ConvertTo-Json -Depth 10
$replayResp | ConvertTo-Json -Depth 10
$statsResp | ConvertTo-Json -Depth 10
if (-not $latestResp.data.taskId) { Write-Error "最新遥测为空。"; exit 1 }
if ([int]$trackResp.data.returnedPoints -lt 2) { Write-Error "轨迹点数量不足。"; exit 1 }
if ([int]$replayResp.data.returnedPoints -lt 1) { Write-Error "回放点数量不足。"; exit 1 }
$stats = @($statsResp.data)
if ($stats.Count -lt 2) { Write-Error "流统计数量不足。"; exit 1 }
if ((@($stats | Where-Object { -not $_.type -or $_.heartbeatCount -lt 1 })).Count -gt 0) {
  Write-Error "存在未完成心跳统计的流类型。"
  exit 1
}
Write-Host "最新遥测 battery=$($latestResp.data.batteryLevel)"
Write-Host "轨迹 returnedPoints=$($trackResp.data.returnedPoints)"
Write-Host "回放 returnedPoints=$($replayResp.data.returnedPoints)"
Write-Host ("流统计类型=" + (($stats | ForEach-Object { $_.type + ':' + $_.heartbeatCount }) -join ','))

Write-Host "[7/8] 校验 WS 鉴权"
$env:TOKEN = $wsToken
$env:WS_URL = "$($wsBase.TrimEnd('/'))/ws/tasks"
& bash "$PSScriptRoot/ws-auth-smoke.sh"
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

Write-Host "[8/8] 校验 WS 重连"
$env:WS_MAX_RETRIES = "2"
$env:WS_RETRY_DELAY_MS = "300"
& bash "$PSScriptRoot/ws-reconnect-smoke.sh"
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

Write-Host "非真机监控联动联调完成。taskId=$taskId"
