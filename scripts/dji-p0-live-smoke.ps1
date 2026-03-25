# DJI Cloud / MQTT / Dock P0 真实联调留证脚本
# 使用方式：
#   $env:BASE_URL="http://localhost:18080"
#   $env:SMOKE_USERNAME="superadmin"
#   $env:SMOKE_PASSWORD="admin123"
#   $env:GATEWAY_SN="DOCK-001"
#   $env:DOCK_KEYWORD="DOCK-001"
#   $env:MIN_SUBSCRIBED_TOPICS="1"
#   $env:REQUIRE_LAST_INBOUND="true"
#   powershell -ExecutionPolicy Bypass -File scripts/dji-p0-live-smoke.ps1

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

$GatewaySn = $env:GATEWAY_SN
$DockKeyword = $env:DOCK_KEYWORD
if ([string]::IsNullOrWhiteSpace($DockKeyword)) {
  $DockKeyword = $GatewaySn
}

$mqttEventLimit = 5
if (-not [string]::IsNullOrWhiteSpace($env:MQTT_EVENT_LIMIT)) {
  [void][int]::TryParse($env:MQTT_EVENT_LIMIT, [ref]$mqttEventLimit)
}

if ([string]::IsNullOrWhiteSpace($env:EXPECT_MQTT_ENABLED)) { $env:EXPECT_MQTT_ENABLED = "true" }
if ([string]::IsNullOrWhiteSpace($env:EXPECT_HTTP_CONFIGURED)) { $env:EXPECT_HTTP_CONFIGURED = "true" }
if ([string]::IsNullOrWhiteSpace($env:EXPECT_CREDENTIALS_CONFIGURED)) { $env:EXPECT_CREDENTIALS_CONFIGURED = "true" }
if ([string]::IsNullOrWhiteSpace($env:MIN_SUBSCRIBED_TOPICS)) { $env:MIN_SUBSCRIBED_TOPICS = "1" }
if ([string]::IsNullOrWhiteSpace($env:REQUIRE_LAST_INBOUND)) { $env:REQUIRE_LAST_INBOUND = "true" }

function Read-BoolExpectation([string]$value) {
  if ([string]::IsNullOrWhiteSpace($value)) {
    return $null
  }
  return $value.Trim().ToLowerInvariant() -eq "true"
}

Write-Host "[1/4] 登录获取 token"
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

$headers = @{ Authorization = "Bearer $token" }

Write-Host "[2/4] Cloud 状态留证"
$statusResp = Invoke-RestMethod -Method Get -Uri "$ApiBase/cloud/status" -Headers $headers
$statusResp | ConvertTo-Json -Depth 10
$statusErrors = @()
$statusData = $statusResp.data

$expectMqttEnabled = Read-BoolExpectation $env:EXPECT_MQTT_ENABLED
$expectHttpConfigured = Read-BoolExpectation $env:EXPECT_HTTP_CONFIGURED
$expectCredentialsConfigured = Read-BoolExpectation $env:EXPECT_CREDENTIALS_CONFIGURED
$requireLastInbound = (Read-BoolExpectation $env:REQUIRE_LAST_INBOUND) -eq $true
$minSubscribedTopics = 0
[void][int]::TryParse($env:MIN_SUBSCRIBED_TOPICS, [ref]$minSubscribedTopics)

if ($null -ne $expectMqttEnabled -and [bool]$statusData.mqttEnabled -ne $expectMqttEnabled) {
  $statusErrors += "mqttEnabled 期望 $expectMqttEnabled，实际 $($statusData.mqttEnabled)"
}
if ($null -ne $expectHttpConfigured -and [bool]$statusData.httpConfigured -ne $expectHttpConfigured) {
  $statusErrors += "httpConfigured 期望 $expectHttpConfigured，实际 $($statusData.httpConfigured)"
}
if ($null -ne $expectCredentialsConfigured -and [bool]$statusData.credentialsConfigured -ne $expectCredentialsConfigured) {
  $statusErrors += "credentialsConfigured 期望 $expectCredentialsConfigured，实际 $($statusData.credentialsConfigured)"
}
if ([int]($statusData.subscribedTopicCount | ForEach-Object { $_ }) -lt $minSubscribedTopics) {
  $statusErrors += "subscribedTopicCount 期望至少 $minSubscribedTopics，实际 $($statusData.subscribedTopicCount)"
}
if ($requireLastInbound -and ([string]::IsNullOrWhiteSpace($statusData.lastInboundTopic) -or $null -eq $statusData.lastInboundAt)) {
  $statusErrors += "要求存在最后一条入站消息，但 lastInboundTopic/lastInboundAt 缺失"
}

if ($statusErrors.Count -gt 0) {
  Write-Error ("Cloud 状态断言失败：`n- " + ($statusErrors -join "`n- "))
  exit 1
}
Write-Host "Cloud 状态断言通过。"

Write-Host "[3/4] 最近 MQTT 事件留证"
$eventsUri = "$ApiBase/mqtt/property/events?limit=$mqttEventLimit"
if (-not [string]::IsNullOrWhiteSpace($GatewaySn)) {
  $eventsUri += "&gatewaySn=$([System.Uri]::EscapeDataString($GatewaySn))"
}
$eventsResp = Invoke-RestMethod -Method Get -Uri $eventsUri -Headers $headers
$eventsResp | ConvertTo-Json -Depth 10
$events = @($eventsResp.data)
if ($events.Count -eq 0) {
  Write-Error "未查询到 MQTT 事件，无法形成真实联调留证。"
  exit 1
}
Write-Host "已获取 $($events.Count) 条 MQTT 事件。"

Write-Host "[4/4] Dock 列表留证"
$docksUri = "$ApiBase/docks"
if (-not [string]::IsNullOrWhiteSpace($DockKeyword)) {
  $docksUri += "?keyword=$([System.Uri]::EscapeDataString($DockKeyword))"
}
$docksResp = Invoke-RestMethod -Method Get -Uri $docksUri -Headers $headers
$docksResp | ConvertTo-Json -Depth 10
$docks = @($docksResp.data)
if ($docks.Count -eq 0) {
  Write-Error "未查询到 Dock 记录，无法形成 Dock 状态留证。"
  exit 1
}
$onlineCount = @($docks | Where-Object { $_.status -eq "ONLINE" }).Count
Write-Host "已获取 $($docks.Count) 条 Dock 记录，其中 ONLINE=$onlineCount。"

Write-Host "DJI P0 真实联调留证完成。"
