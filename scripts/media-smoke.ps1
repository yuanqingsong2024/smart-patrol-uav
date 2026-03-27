# 媒体上传闭环联调脚本：上传 → 回调 → 预览 → 删除
# 使用方式：
#   $env:BASE_URL="http://localhost:8080"; $env:USERNAME="admin"; $env:PASSWORD="admin123"; $env:MEDIA_CALLBACK_SECRET="***"; powershell -ExecutionPolicy Bypass -File scripts/media-smoke.ps1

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
$CallbackSecret = $env:MEDIA_CALLBACK_SECRET
if ([string]::IsNullOrWhiteSpace($CallbackSecret)) {
  $CallbackSecret = $env:CALLBACK_SECRET
}

Write-Host "[1/6] 登录获取 token"
$loginPayload = @{ username = $Username; password = $Password } | ConvertTo-Json
$loginResp = Invoke-RestMethod -Method Post -Uri "$ApiBase/auth/login" -ContentType "application/json" -Body $loginPayload
$token = $loginResp.data.token
if ([string]::IsNullOrWhiteSpace($token)) {
  Write-Error "登录失败或未返回 token。"
  exit 1
}

$headers = @{ Authorization = "Bearer $token" }

$tempFile = New-TemporaryFile
"demo media" | Set-Content -Path $tempFile
$fileBytes = [System.IO.File]::ReadAllBytes($tempFile)
$fileSize = $fileBytes.Length

Write-Host "[2/6] 获取上传凭证"
$credPayload = @{ fileName = "demo.txt"; size = $fileSize; contentType = "text/plain"; mediaType = "VIDEO" } | ConvertTo-Json
$credResp = Invoke-RestMethod -Method Post -Uri "$ApiBase/media/upload/credentials" -Headers $headers -ContentType "application/json" -Body $credPayload
$uploadId = $credResp.data.uploadId
$signature = $credResp.data.signature
$mediaId = $credResp.data.mediaId
$objectKey = $credResp.data.objectKey
if (-not $uploadId -or -not $mediaId) {
  Write-Error "获取上传凭证失败。"
  exit 1
}

Write-Host "[3/6] 上传文件"
$form = @{ uploadId = $uploadId; signature = $signature; file = Get-Item $tempFile }
$uploadResp = Invoke-RestMethod -Method Post -Uri "$ApiBase/media/upload" -Headers $headers -Form $form
if (-not $uploadResp.data.status) {
  Write-Error "上传失败。"
  exit 1
}

Write-Host "[4/6] 上传回调"
if (-not [string]::IsNullOrWhiteSpace($CallbackSecret)) {
  $timestamp = [DateTimeOffset]::Now.ToUnixTimeSeconds()
  $nonce = "nonce-$timestamp"
  $payload = "$uploadId`:$objectKey`:$timestamp`:$nonce"
  $hmac = New-Object System.Security.Cryptography.HMACSHA256
  $hmac.Key = [Text.Encoding]::UTF8.GetBytes($CallbackSecret)
  $signatureCb = [Convert]::ToBase64String($hmac.ComputeHash([Text.Encoding]::UTF8.GetBytes($payload)))
  $signatureCb = $signatureCb.TrimEnd('=') -replace '\+','-' -replace '/','_'

  $callbackPayload = @{
    uploadId = $uploadId
    objectKey = $objectKey
    fileName = "demo.txt"
    size = $fileSize
    contentType = "text/plain"
    status = "OK"
    timestamp = $timestamp
    nonce = $nonce
    signature = $signatureCb
  } | ConvertTo-Json
  $callbackResp = Invoke-RestMethod -Method Post -Uri "$ApiBase/media/upload/callback" -Headers $headers -ContentType "application/json" -Body $callbackPayload
  if (-not $callbackResp.data.status) {
    Write-Error "回调失败。"
    exit 1
  }
} else {
  Write-Host "未设置 MEDIA_CALLBACK_SECRET，跳过回调步骤。"
}

Write-Host "[5/6] 获取预览地址"
$previewResp = Invoke-RestMethod -Method Get -Uri "$ApiBase/media/$mediaId/preview" -Headers $headers
if (-not $previewResp.data.url) {
  Write-Error "预览地址获取失败。"
  exit 1
}
Write-Host "预览地址：$($previewResp.data.url)"

Write-Host "[6/6] 删除资源"
$deleteResp = Invoke-RestMethod -Method Delete -Uri "$ApiBase/media/$mediaId?purge=false" -Headers $headers
if (-not $deleteResp.data.status) {
  Write-Error "删除失败。"
  exit 1
}

Remove-Item -Force $tempFile
Write-Host "媒体闭环联调完成。"
