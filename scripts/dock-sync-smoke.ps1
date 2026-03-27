# Dock 状态同步联调脚本
# 使用方式：
#   $env:BASE_URL="http://localhost:8080"; $env:USERNAME="admin"; $env:PASSWORD="admin123"; $env:DOCK_CODE="DOCK-001"; powershell -ExecutionPolicy Bypass -File scripts/dock-sync-smoke.ps1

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
$DockCode = $env:DOCK_CODE
if ([string]::IsNullOrWhiteSpace($DockCode)) {
  $DockCode = "DOCK-001"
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

Write-Host "[2/3] 同步 Dock 状态"
$syncPayload = @{ code = $DockCode; name = "联调机库"; status = "ONLINE"; location = "20.00,30.00" } | ConvertTo-Json
$syncResp = Invoke-RestMethod -Method Post -Uri "$ApiBase/docks/sync" -Headers $headers -ContentType "application/json" -Body $syncPayload
$dockId = $syncResp.data.id
if (-not $dockId) {
  Write-Error "同步失败。"
  exit 1
}
Write-Host "同步成功，dockId=$dockId"

Write-Host "[3/3] 查询 Dock 列表"
Invoke-RestMethod -Method Get -Uri "$ApiBase/docks" -Headers $headers
