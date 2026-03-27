# 一键部署前后端与依赖服务
# 用法：
#   powershell -ExecutionPolicy Bypass -File scripts/deploy-all.ps1
#   powershell -ExecutionPolicy Bypass -File scripts/deploy-all.ps1 mini
#   powershell -ExecutionPolicy Bypass -File scripts/deploy-all.ps1 full
#   powershell -ExecutionPolicy Bypass -File scripts/deploy-all.ps1 down

param(
  [string]$Mode = "default",
  [string]$Action = "up"
)

$validModes = @("default", "mini", "full")
$validActions = @("up", "down", "restart", "logs", "ps")

if ($validActions -contains $Mode -and $Action -eq "up") {
  $Action = $Mode
  $Mode = "default"
}

if (-not ($validModes -contains $Mode)) {
  Write-Error "不支持的模式: $Mode。可选: default / mini / full"
  exit 1
}

if (-not ($validActions -contains $Action)) {
  Write-Error "不支持的动作: $Action。可选: up / down / restart / logs / ps"
  exit 1
}

$rootDir = (Resolve-Path "$PSScriptRoot\..").Path
$composeFile = switch ($Mode) {
  "mini" { "docker-compose.mini.yml" }
  "full" { "docker-compose.full.yml" }
  default { "docker-compose.yml" }
}

docker info *> $null
if ($LASTEXITCODE -ne 0) {
  Write-Error "Docker 引擎未启动，请先启动 Docker Desktop。"
  exit 1
}

Push-Location $rootDir
try {
  switch ($Action) {
    "up" {
      Write-Host "[deploy] 模式: $Mode"
      Write-Host "[deploy] Compose: $composeFile"
      docker compose -f $composeFile up -d --build
      Write-Host ""
      Write-Host "部署完成。访问地址："
      Write-Host "- 前端: http://localhost:15173"
      Write-Host "- 后端: http://localhost:18080"
      if ($Mode -ne "mini") {
        Write-Host "- MinIO: http://localhost:19001"
        Write-Host "- Kafka: localhost:19092"
      }
      Write-Host ""
      Write-Host "查看状态: powershell -ExecutionPolicy Bypass -File scripts/deploy-all.ps1 $Mode ps"
      Write-Host "查看日志: powershell -ExecutionPolicy Bypass -File scripts/deploy-all.ps1 $Mode logs"
    }
    "down" { docker compose -f $composeFile down }
    "restart" {
      docker compose -f $composeFile down
      docker compose -f $composeFile up -d --build
    }
    "logs" { docker compose -f $composeFile logs --tail=200 }
    "ps" { docker compose -f $composeFile ps }
  }
}
finally {
  Pop-Location
}
