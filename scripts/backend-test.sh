#!/usr/bin/env bash
set -euo pipefail

# 使用 Maven Docker 镜像执行后端测试，避免依赖本机 Maven。
# 使用方式：
#   bash scripts/backend-test.sh

ROOT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
MAVEN_IMAGE="${MAVEN_IMAGE:-maven:3.9.6-eclipse-temurin-17}"

if ! command -v docker >/dev/null 2>&1; then
  echo "缺少 docker 命令，无法执行容器化测试。" >&2
  exit 1
fi

docker run --rm \
  -v "${ROOT_DIR}:/workspace" \
  -w /workspace \
  "${MAVEN_IMAGE}" \
  mvn -f backend/pom.xml -pl platform test
