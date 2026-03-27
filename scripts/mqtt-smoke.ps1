# MQTT 真实链路联调脚本：订阅 → 发布 → 拉取最后消息
# 使用方式：
#   $env:BASE_URL="http://localhost:8080"; $env:USERNAME="admin"; $env:PASSWORD="admin123"; $env:TOPIC="smartpatrol/test"; $env:PAYLOAD="hello"; powershell -ExecutionPolicy Bypass -File scripts/mqtt-smoke.ps1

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
$Topic = $env:TOPIC
if ([string]::IsNullOrWhiteSpace($Topic)) {
  $Topic = "smartpatrol/test"
}
$Payload = $env:PAYLOAD
if ([string]::IsNullOrWhiteSpace($Payload)) {
  $Payload = "hello"
}

Write-Host "[1/4] 登录获取 token"
$loginPayload = @{ username = $Username; password = $Password } | ConvertTo-Json
$loginResp = Invoke-RestMethod -Method Post -Uri "$ApiBase/auth/login" -ContentType "application/json" -Body $loginPayload
$token = $loginResp.data.token
if ([string]::IsNullOrWhiteSpace($token)) {
  Write-Error "登录失败或未返回 token。"
  exit 1
}
$headers = @{ Authorization = "Bearer $token" }

Write-Host "[2/4] 订阅主题：$Topic"
$subPayload = @{ topic = $Topic } | ConvertTo-Json
Invoke-RestMethod -Method Post -Uri "$ApiBase/mqtt/client/subscribe" -Headers $headers -ContentType "application/json" -Body $subPayload | Out-Null

Write-Host "[3/4] 发布消息"
$pubPayload = @{ topic = $Topic; payload = $Payload } | ConvertTo-Json
Invoke-RestMethod -Method Post -Uri "$ApiBase/mqtt/client/publish" -Headers $headers -ContentType "application/json" -Body $pubPayload | Out-Null

Start-Sleep -Seconds 1

Write-Host "[4/4] 拉取最后消息"
Invoke-RestMethod -Method Get -Uri "$ApiBase/mqtt/client/last-message?topic=$Topic" -Headers $headers
