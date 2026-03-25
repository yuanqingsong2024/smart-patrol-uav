# DJI 环境变量预检脚本
# 用法：
#   powershell -ExecutionPolicy Bypass -File scripts/dji-env-check.ps1
#   $env:DJI_ENV_FILE = ".env.dji"; powershell -ExecutionPolicy Bypass -File scripts/dji-env-check.ps1

$envFile = $env:DJI_ENV_FILE
if ([string]::IsNullOrWhiteSpace($envFile)) {
  $envFile = ".env.dji"
}

if (-not (Test-Path $envFile)) {
  Write-Error "未找到 DJI 环境文件: $envFile。可先执行: Copy-Item .env.dji.example .env.dji"
  exit 1
}

$values = @{}
Get-Content $envFile | ForEach-Object {
  if ($_ -match '^[A-Za-z_][A-Za-z0-9_]*=') {
    $name, $value = $_ -split '=', 2
    $values[$name] = $value
  }
}

$errors = New-Object System.Collections.Generic.List[string]

function Require-Value([string]$name) {
  if (-not $values.ContainsKey($name) -or [string]::IsNullOrWhiteSpace($values[$name])) {
    $errors.Add("$name 未配置")
  }
}

Require-Value "DJI_APP_ID"
Require-Value "DJI_APP_KEY"
Require-Value "DJI_APP_SECRET"
Require-Value "DJI_APP_LICENSE"
Require-Value "DJI_HTTP_BASE_URL"
Require-Value "DJI_MQTT_ENABLED"

$mqttEnabled = $null
if ($values.ContainsKey("DJI_MQTT_ENABLED")) {
  $raw = $values["DJI_MQTT_ENABLED"].Trim().ToLowerInvariant()
  if ($raw -eq "true" -or $raw -eq "false") {
    $mqttEnabled = $raw -eq "true"
  }
  else {
    $errors.Add("DJI_MQTT_ENABLED 仅允许 true 或 false")
  }
}

if ($mqttEnabled -eq $true) {
  Require-Value "DJI_MQTT_BROKER_URL"
  Require-Value "DJI_MQTT_CLIENT_ID"
  Require-Value "DJI_MQTT_USERNAME"
  Require-Value "DJI_MQTT_PASSWORD"
  Require-Value "DJI_MQTT_DEFAULT_TOPICS"
}

if ($values.ContainsKey("DJI_MQTT_DEFAULT_TOPICS") -and -not [string]::IsNullOrWhiteSpace($values["DJI_MQTT_DEFAULT_TOPICS"])) {
  if ($values["DJI_MQTT_DEFAULT_TOPICS"].IndexOf('/') -lt 0) {
    $errors.Add("DJI_MQTT_DEFAULT_TOPICS 看起来不是合法主题列表")
  }
}

if ($errors.Count -gt 0) {
  Write-Error ("DJI 环境预检失败：`n- " + ($errors -join "`n- "))
  exit 1
}

Write-Host "DJI 环境预检通过：$envFile"
