#!/usr/bin/env bash
set -euo pipefail

# 加载 .env.dji 到当前 shell 进程
# 用法：
#   source scripts/load-dji-env.sh
#   DJI_ENV_FILE=.env.dji source scripts/load-dji-env.sh

ENV_FILE="${DJI_ENV_FILE:-.env.dji}"

if [ ! -f "$ENV_FILE" ]; then
  echo "未找到 DJI 环境文件: $ENV_FILE" >&2
  echo "可先执行: cp .env.dji.example .env.dji" >&2
  return 1 2>/dev/null || exit 1
fi

set -a
# shellcheck disable=SC1090
. "$ENV_FILE"
set +a

echo "已加载 DJI 环境变量文件: $ENV_FILE"
