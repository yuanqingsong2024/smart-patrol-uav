# 加载 .env.dji 到当前 PowerShell 进程
# 用法：
#   . .\scripts\load-dji-env.ps1
#   $env:DJI_ENV_FILE = ".env.dji"; . .\scripts\load-dji-env.ps1

$envFile = $env:DJI_ENV_FILE
if ([string]::IsNullOrWhiteSpace($envFile)) {
  $envFile = ".env.dji"
}

if (-not (Test-Path $envFile)) {
  Write-Error "未找到 DJI 环境文件: $envFile。可先执行: Copy-Item .env.dji.example .env.dji"
  return
}

Get-Content $envFile | ForEach-Object {
  if ($_ -match '^[A-Za-z_][A-Za-z0-9_]*=') {
    $name, $value = $_ -split '=', 2
    [System.Environment]::SetEnvironmentVariable($name, $value, 'Process')
  }
}

Write-Host "已加载 DJI 环境变量文件: $envFile"
