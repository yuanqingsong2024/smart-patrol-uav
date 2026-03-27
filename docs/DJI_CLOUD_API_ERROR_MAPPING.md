# DJI Cloud API 错误码映射与重试策略

本文档用于描述 DJI Cloud API 错误码与平台 `ERROR_*` 的映射原则，以及重试/告警策略。

## 1. 映射原则
- 保留原始 `djiErrorCode` 与 `djiMessage`
- 平台错误码使用 `docs/ERROR_CODES.md` 的模块码段
- 映射失败时归为 `1000` 未知错误

## 2. 错误分级（建议）
- **INFO**：可忽略或无需重试
- **WARN**：可重试（短暂失败/网络抖动）
- **ERROR**：需要人工介入或告警
- **CRITICAL**：立即告警/阻断业务

## 3. 重试与告警策略（建议）
- 网络类错误：指数退避重试（最多 3 次）
- 鉴权类错误：不重试，立即告警
- 业务校验错误：不重试，记录审计

## 4. 映射示例（示意）
> 具体错误码需以 DJI 官方文档为准。

| DJI 错误类型 | 平台错误码 | 级别 | 建议处理 |
| --- | --- | --- | --- |
| AUTH_EXPIRED | 1002 | ERROR | 触发 Token 刷新与告警 |
| PARAM_INVALID | 1001 | WARN | 记录并返回错误 |
| RATE_LIMIT | 1006 | WARN | 退避重试 |
| DEVICE_OFFLINE | 4000 | ERROR | 记录并告警 |

## 5. 落地要求
- 统一错误码结构输出（`code/message/detail`）
- 日志记录包含 `djiErrorCode`

