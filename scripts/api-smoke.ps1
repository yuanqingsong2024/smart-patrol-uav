# 最小联调脚本：登录 → 设备 → 航线 → 计划 → 任务 → 监控
# 使用方式：
#   $env:BASE_URL="http://localhost:18080"; $env:SMOKE_USERNAME="superadmin"; $env:SMOKE_PASSWORD="admin123"; powershell -ExecutionPolicy Bypass -File scripts/api-smoke.ps1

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

Write-Host "[1/7] 登录中: $ApiBase/auth/login"
$loginPayload = @{ username = $Username; password = $Password } | ConvertTo-Json -Compress
$loginPayloadFile = Join-Path $env:TEMP ("smart-patrol-login-" + [guid]::NewGuid().ToString("N") + ".json")
[System.IO.File]::WriteAllText($loginPayloadFile, $loginPayload, [System.Text.Encoding]::UTF8)
$loginRespText = curl.exe -sS -X POST "$ApiBase/auth/login" -H "Content-Type: application/json" --data-binary "@$loginPayloadFile"
Remove-Item $loginPayloadFile -ErrorAction SilentlyContinue
$loginResp = $loginRespText | ConvertFrom-Json
$token = $loginResp.data.token
if ([string]::IsNullOrWhiteSpace($token)) {
  $loginRespText | Write-Host
  Write-Error "登录失败或未返回 token。"
  exit 1
}
Write-Host "登录成功，已获取 token。"

$headers = @{ Authorization = "Bearer $token" }

Write-Host "[2/7] 创建设备"
$deviceSn = "SMOKE-$([DateTimeOffset]::Now.ToUnixTimeSeconds())"
$devicePayload = @{ serialNumber = $deviceSn; name = "联调设备"; status = "ONLINE"; batteryLevel = 100 } | ConvertTo-Json
$deviceResp = Invoke-RestMethod -Method Post -Uri "$ApiBase/devices" -Headers $headers -ContentType "application/json" -Body $devicePayload
$deviceId = $deviceResp.data.id
if (-not $deviceId) {
  Write-Error "创建设备失败。"
  exit 1
}
Write-Host "设备创建成功，ID=$deviceId"

Write-Host "[3/7] 创建航线"
$routePayload = @{ name = "联调航线"; type = "AUTO"; projectId = $null; description = "联调脚本自动生成" } | ConvertTo-Json
$routeResp = Invoke-RestMethod -Method Post -Uri "$ApiBase/routes" -Headers $headers -ContentType "application/json" -Body $routePayload
$routeId = $routeResp.data.id
if (-not $routeId) {
  Write-Error "创建航线失败。"
  exit 1
}
Write-Host "航线创建成功，ID=$routeId"

Write-Host "[4/7] 创建计划"
$planPayload = @{ name = "联调计划"; deviceId = $deviceId; routeId = $routeId; description = "联调脚本自动生成" } | ConvertTo-Json
$planResp = Invoke-RestMethod -Method Post -Uri "$ApiBase/plans" -Headers $headers -ContentType "application/json" -Body $planPayload
$planId = $planResp.data.id
if (-not $planId) {
  Write-Error "创建计划失败。"
  exit 1
}
Write-Host "计划创建成功，ID=$planId"

Write-Host "[5/7] 提交并审核计划"
Invoke-RestMethod -Method Post -Uri "$ApiBase/plans/$planId/submit" -Headers $headers | Out-Null
Invoke-RestMethod -Method Post -Uri "$ApiBase/plans/$planId/approve" -Headers $headers | Out-Null
Write-Host "计划已提交并审核通过。"

Write-Host "[6/7] 生成任务并启动"
Invoke-RestMethod -Method Post -Uri "$ApiBase/plans/$planId/generate" -Headers $headers | Out-Null
$taskListResp = Invoke-RestMethod -Method Get -Uri "$ApiBase/tasks?planId=$planId" -Headers $headers
$taskId = $null
if ($taskListResp.data.items) {
  $taskId = $taskListResp.data.items[0].id
} elseif ($taskListResp.data) {
  $taskId = $taskListResp.data[0].id
}
if (-not $taskId) {
  Write-Error "未找到生成任务。"
  exit 1
}
Invoke-RestMethod -Method Post -Uri "$ApiBase/tasks/$taskId/start" -Headers $headers | Out-Null
Write-Host "任务启动成功，ID=$taskId"

Write-Host "[7/7] 拉取任务摘要与 WS 地址"
Invoke-RestMethod -Method Get -Uri "$ApiBase/tasks/$taskId/summary" -Headers $headers | Out-Null
$wsBase = $env:WS_BASE_URL
if ([string]::IsNullOrWhiteSpace($wsBase)) {
  $wsBase = "ws://localhost:18080"
}
Write-Host "可使用以下 WS 地址验证实时推送："
Write-Host "$($wsBase.TrimEnd('/'))/ws/tasks?token=$token"
Write-Host "联调完成。"
