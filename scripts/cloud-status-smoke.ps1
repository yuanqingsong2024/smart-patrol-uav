# Cloud Adapter 状态检查脚本
# 使用方式：
#   $env:BASE_URL="http://localhost:18080"; $env:SMOKE_USERNAME="superadmin"; $env:SMOKE_PASSWORD="admin123"; powershell -ExecutionPolicy Bypass -File scripts/cloud-status-smoke.ps1
# 真实环境示例：
#   $env:BASE_URL="http://localhost:18080"
#   $env:SMOKE_USERNAME="superadmin"
#   $env:SMOKE_PASSWORD="admin123"
#   $env:EXPECT_MQTT_ENABLED="true"
#   $env:EXPECT_HTTP_CONFIGURED="true"
#   $env:EXPECT_CREDENTIALS_CONFIGURED="true"
#   $env:MIN_SUBSCRIBED_TOPICS="1"
#   $env:REQUIRE_LAST_INBOUND="false"
#   powershell -ExecutionPolicy Bypass -File scripts/cloud-status-smoke.ps1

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

Write-Host "[1/2] 登录获取 token"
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

Write-Host "[2/2] 获取 Cloud Adapter 状态"
$statusResp = Invoke-RestMethod -Method Get -Uri "$ApiBase/cloud/status" -Headers @{ Authorization = "Bearer $token" }
$statusResp | ConvertTo-Json -Depth 10

$errors = @()
$data = $statusResp.data

function Read-BoolExpectation([string]$value) {
  if ([string]::IsNullOrWhiteSpace($value)) {
    return $null
  }
  return $value.Trim().ToLowerInvariant() -eq "true"
}

$expectMqttEnabled = Read-BoolExpectation $env:EXPECT_MQTT_ENABLED
$expectHttpConfigured = Read-BoolExpectation $env:EXPECT_HTTP_CONFIGURED
$expectCredentialsConfigured = Read-BoolExpectation $env:EXPECT_CREDENTIALS_CONFIGURED
$requireLastInbound = (Read-BoolExpectation $env:REQUIRE_LAST_INBOUND) -eq $true
$minSubscribedTopics = 0
if (-not [string]::IsNullOrWhiteSpace($env:MIN_SUBSCRIBED_TOPICS)) {
  [void][int]::TryParse($env:MIN_SUBSCRIBED_TOPICS, [ref]$minSubscribedTopics)
}

if ($null -ne $expectMqttEnabled -and [bool]$data.mqttEnabled -ne $expectMqttEnabled) {
  $errors += "mqttEnabled 期望 $expectMqttEnabled，实际 $($data.mqttEnabled)"
}
if ($null -ne $expectHttpConfigured -and [bool]$data.httpConfigured -ne $expectHttpConfigured) {
  $errors += "httpConfigured 期望 $expectHttpConfigured，实际 $($data.httpConfigured)"
}
if ($null -ne $expectCredentialsConfigured -and [bool]$data.credentialsConfigured -ne $expectCredentialsConfigured) {
  $errors += "credentialsConfigured 期望 $expectCredentialsConfigured，实际 $($data.credentialsConfigured)"
}
if ([int]($data.subscribedTopicCount | ForEach-Object { $_ }) -lt $minSubscribedTopics) {
  $errors += "subscribedTopicCount 期望至少 $minSubscribedTopics，实际 $($data.subscribedTopicCount)"
}
if ($requireLastInbound -and ([string]::IsNullOrWhiteSpace($data.lastInboundTopic) -or $null -eq $data.lastInboundAt)) {
  $errors += "要求存在最后一条入站消息，但 lastInboundTopic/lastInboundAt 缺失"
}

if ($errors.Count -gt 0) {
  Write-Error ("Cloud 状态断言失败：`n- " + ($errors -join "`n- "))
  exit 1
}

Write-Host "Cloud 状态断言通过。"
