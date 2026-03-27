# 一键清理环境脚本
# 用法：
#   powershell -ExecutionPolicy Bypass -File scripts/cleanup-all.ps1
#   powershell -ExecutionPolicy Bypass -File scripts/cleanup-all.ps1 mini
#   powershell -ExecutionPolicy Bypass -File scripts/cleanup-all.ps1 full purge

param(
  [string]$Mode = "default",
  [string]$Purge = ""
)

if ($Mode -notin @("default", "mini", "full")) {
  Write-Error "不支持的模式: $Mode。可选: default / mini / full"
  exit 1
}

$composeFile = switch ($Mode) {
  "mini" { "docker-compose.mini.yml" }
  "full" { "docker-compose.full.yml" }
  default { "docker-compose.yml" }
}

$removeVolumes = $Purge -eq "purge"

docker info *> $null
if ($LASTEXITCODE -ne 0) {
  Write-Error "Docker 引擎未启动，请先启动 Docker Desktop。"
  exit 1
}

Write-Host "[cleanup] 模式: $Mode"
Write-Host "[cleanup] Compose: $composeFile"
if ($removeVolumes) {
  Write-Host "[cleanup] 将删除卷数据。"
}
else {
  Write-Host "[cleanup] 默认保留卷数据。"
}

$args = @("compose", "-f", $composeFile, "down", "--remove-orphans")
if ($removeVolumes) {
  $args += "--volumes"
}

docker @args

Write-Host "清理完成。"
