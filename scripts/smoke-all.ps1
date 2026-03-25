# 一键 smoke 验收脚本
# 用法：
#   powershell -ExecutionPolicy Bypass -File scripts/smoke-all.ps1
#   powershell -ExecutionPolicy Bypass -File scripts/smoke-all.ps1 mini
#   powershell -ExecutionPolicy Bypass -File scripts/smoke-all.ps1 full
# 真实 Cloud 严格模式示例：
#   $env:CLOUD_SMOKE_PROFILE="live"
#   $env:EXPECT_MQTT_ENABLED="true"
#   $env:EXPECT_HTTP_CONFIGURED="true"
#   $env:EXPECT_CREDENTIALS_CONFIGURED="true"
#   $env:MIN_SUBSCRIBED_TOPICS="1"
#   $env:REQUIRE_LAST_INBOUND="true"
#   powershell -ExecutionPolicy Bypass -File scripts/smoke-all.ps1 mini

param(
  [string]$Mode = "default"
)

$ErrorActionPreference = "Stop"
$cloudSmokeProfile = $env:CLOUD_SMOKE_PROFILE
if ([string]::IsNullOrWhiteSpace($cloudSmokeProfile)) {
  $cloudSmokeProfile = "default"
}

if ($Mode -notin @("default", "mini", "full")) {
  Write-Error "不支持的模式: $Mode。可选: default / mini / full"
  exit 1
}

if ($cloudSmokeProfile -notin @("default", "live")) {
  Write-Error "不支持的 CLOUD_SMOKE_PROFILE: $cloudSmokeProfile。可选: default / live"
  exit 1
}

Write-Host "[smoke] 1/4 健康检查"
powershell -ExecutionPolicy Bypass -File "$PSScriptRoot\check-deploy.ps1" $Mode
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

Write-Host ""
Write-Host "[smoke] 2/4 主链路联调"
powershell -ExecutionPolicy Bypass -File "$PSScriptRoot\api-smoke.ps1"
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

Write-Host ""
Write-Host "[smoke] 3/4 Cloud 状态检查"
if ($cloudSmokeProfile -eq "live") {
  if ([string]::IsNullOrWhiteSpace($env:EXPECT_MQTT_ENABLED)) { $env:EXPECT_MQTT_ENABLED = "true" }
  if ([string]::IsNullOrWhiteSpace($env:EXPECT_HTTP_CONFIGURED)) { $env:EXPECT_HTTP_CONFIGURED = "true" }
  if ([string]::IsNullOrWhiteSpace($env:EXPECT_CREDENTIALS_CONFIGURED)) { $env:EXPECT_CREDENTIALS_CONFIGURED = "true" }
  if ([string]::IsNullOrWhiteSpace($env:MIN_SUBSCRIBED_TOPICS)) { $env:MIN_SUBSCRIBED_TOPICS = "1" }
  if ([string]::IsNullOrWhiteSpace($env:REQUIRE_LAST_INBOUND)) { $env:REQUIRE_LAST_INBOUND = "true" }
  Write-Host "Cloud 状态检查使用 live 严格模式。"
}
powershell -ExecutionPolicy Bypass -File "$PSScriptRoot\cloud-status-smoke.ps1"
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

Write-Host ""
if (-not [string]::IsNullOrWhiteSpace($env:MEDIA_CALLBACK_SECRET) -or -not [string]::IsNullOrWhiteSpace($env:CALLBACK_SECRET)) {
  Write-Host "[smoke] 4/4 媒体闭环联调"
  powershell -ExecutionPolicy Bypass -File "$PSScriptRoot\media-smoke.ps1"
  if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
}
else {
  Write-Host "[smoke] 4/4 媒体闭环联调已跳过（未设置 MEDIA_CALLBACK_SECRET）"
}

Write-Host ""
Write-Host "Smoke 验收完成。"
