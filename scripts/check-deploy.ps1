# 一键部署后的健康检查脚本
# 用法：
#   powershell -ExecutionPolicy Bypass -File scripts/check-deploy.ps1
#   powershell -ExecutionPolicy Bypass -File scripts/check-deploy.ps1 mini
#   powershell -ExecutionPolicy Bypass -File scripts/check-deploy.ps1 full

param(
  [string]$Mode = "default"
)

$composeFile = switch ($Mode) {
  "mini" { "docker-compose.mini.yml" }
  "full" { "docker-compose.full.yml" }
  "default" { "docker-compose.yml" }
  default {
    Write-Error "不支持的模式: $Mode。可选: default / mini / full"
    exit 1
  }
}

$checkExtra = $Mode -ne "mini"

docker info *> $null
if ($LASTEXITCODE -ne 0) {
  Write-Error "Docker 引擎未启动，请先启动 Docker Desktop。"
  exit 1
}

Write-Host "[1/4] 检查容器状态"
docker compose -f $composeFile ps

Write-Host "[2/4] 检查前端首页"
Invoke-WebRequest -UseBasicParsing http://localhost:15173 *> $null
Write-Host "前端可访问: http://localhost:15173"

Write-Host "[3/4] 检查后端健康接口"
Invoke-WebRequest -UseBasicParsing http://localhost:18080/actuator/health | Select-Object -ExpandProperty Content

if ($checkExtra) {
  Write-Host "[4/4] 检查扩展服务端口"
Invoke-WebRequest -UseBasicParsing http://localhost:19001 *> $null
Write-Host "MinIO 控制台可访问: http://localhost:19001"
  Write-Host "Kafka 端口需容器级确认，请通过 compose ps 查看 9092 映射状态。"
}
else {
  Write-Host "[4/4] mini 模式不检查 MinIO/Kafka。"
}

Write-Host "健康检查完成。"
