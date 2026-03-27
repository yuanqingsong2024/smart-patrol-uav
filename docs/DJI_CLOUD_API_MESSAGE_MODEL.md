# DJI Cloud API 统一消息模型（平台内部）

本文档定义 Cloud API 消息进入平台后的统一模型，用于不同模块之间的解耦与复用。

## 1. 统一 Envelope
参考 `docs/KAFKA_TOPICS.md` 的消息包裹格式：
```json
{
  "eventId": "uuid",
  "eventType": "TASK_STATUS",
  "occurredAt": "2026-01-27T12:00:00Z",
  "tenantId": "tenant-1",
  "projectId": "project-1",
  "source": "cloud-adapter",
  "version": 1,
  "payload": {}
}
```

## 2. 事件类型枚举（建议）
- `DEVICE_STATUS`
- `DEVICE_TELEMETRY`
- `TASK_STATUS`
- `TASK_PROGRESS`
- `ALERT_EVENT`
- `MEDIA_EVENT`

## 3. 处理原则
- 统一经过 Adapter 转换成内部事件
- 业务服务只依赖内部事件结构
- 新版本通过 `version` 升级或新增事件类型
