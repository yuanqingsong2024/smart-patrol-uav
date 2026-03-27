# 使用 Maven Docker 镜像执行后端测试，避免依赖本机 Maven。
# 使用方式：
#   powershell -ExecutionPolicy Bypass -File scripts/backend-test.ps1

$rootDir = (Resolve-Path "$PSScriptRoot\..").Path
$mavenImage = $env:MAVEN_IMAGE
if ([string]::IsNullOrWhiteSpace($mavenImage)) {
  $mavenImage = "maven:3.9.6-eclipse-temurin-17"
}

docker run --rm `
  -v "${rootDir}:/workspace" `
  -w /workspace `
  $mavenImage `
  mvn -f backend/pom.xml -pl platform test
