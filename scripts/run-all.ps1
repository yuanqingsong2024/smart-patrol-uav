# 单命令总控脚本：部署 → 健康检查 → smoke 验收
# 用法：
#   powershell -ExecutionPolicy Bypass -File scripts/run-all.ps1
#   powershell -ExecutionPolicy Bypass -File scripts/run-all.ps1 mini
#   powershell -ExecutionPolicy Bypass -File scripts/run-all.ps1 full
#   powershell -ExecutionPolicy Bypass -File scripts/run-all.ps1 full deploy-only
#   powershell -ExecutionPolicy Bypass -File scripts/run-all.ps1 default cleanup purge

param(
  [string]$Mode = "default",
  [string]$Action = "all",
  [string]$Purge = ""
)

$ErrorActionPreference = "Stop"

if ($Mode -notin @("default", "mini", "full")) {
  Write-Error "不支持的模式: $Mode。可选: default / mini / full"
  exit 1
}

if ($Action -notin @("all", "deploy-only", "check-only", "smoke-only", "cleanup")) {
  Write-Error "不支持的动作: $Action。可选: all / deploy-only / check-only / smoke-only / cleanup"
  exit 1
}

function Test-DockerEngine {
  $process = Start-Process -FilePath "docker" -ArgumentList "info" -NoNewWindow -PassThru -Wait -RedirectStandardOutput "$env:TEMP\smart-patrol-docker-info.out" -RedirectStandardError "$env:TEMP\smart-patrol-docker-info.err"
  return $process.ExitCode -eq 0
}

if (-not (Test-DockerEngine)) {
  Write-Host "[run-all] 检测到 Docker 引擎未启动。" -ForegroundColor Yellow
  Write-Host "请先启动 Docker Desktop，并确认 Linux Engine 可用后再重新执行。" -ForegroundColor Yellow
  Write-Host "建议操作：" -ForegroundColor Cyan
  Write-Host "1. 打开 Docker Desktop" -ForegroundColor Cyan
  Write-Host "2. 等待状态显示为 Running" -ForegroundColor Cyan
  Write-Host "3. 重新执行：npm run ops:run:mini" -ForegroundColor Cyan
  exit 1
}

function Run-Deploy {
  Write-Host "[run-all] 执行部署"
  powershell -ExecutionPolicy Bypass -File "$PSScriptRoot\deploy-all.ps1" $Mode up
  if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
}

function Run-Check {
  Write-Host "[run-all] 执行健康检查"
  powershell -ExecutionPolicy Bypass -File "$PSScriptRoot\check-deploy.ps1" $Mode
  if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
}

function Run-Smoke {
  Write-Host "[run-all] 执行 smoke 验收"
  powershell -ExecutionPolicy Bypass -File "$PSScriptRoot\smoke-all.ps1" $Mode
  if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
}

function Run-Cleanup {
  Write-Host "[run-all] 执行环境清理"
  if ($Purge -eq "purge") {
    powershell -ExecutionPolicy Bypass -File "$PSScriptRoot\cleanup-all.ps1" $Mode purge
  }
  else {
    powershell -ExecutionPolicy Bypass -File "$PSScriptRoot\cleanup-all.ps1" $Mode
  }
  if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
}

switch ($Action) {
  "all" {
    Run-Deploy
    Write-Host ""
    Run-Check
    Write-Host ""
    Run-Smoke
  }
  "deploy-only" { Run-Deploy }
  "check-only" { Run-Check }
  "smoke-only" { Run-Smoke }
  "cleanup" { Run-Cleanup }
}

Write-Host ""
Write-Host "[run-all] 执行完成。模式: $Mode，动作: $Action"
