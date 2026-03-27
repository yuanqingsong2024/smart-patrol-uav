# Kafka Topic 规划与消息格式

本文档定义平台内 Kafka 主题规划、命名规范、消息格式与分区策略，便于后续 Cloud Adapter/平台内服务对接。

## 1. 命名规范
- 统一前缀：`smartpatrol`
- 业务域：`device` / `task` / `alert` / `media` / `algorithm` / `audit`
- 事件类型：`telemetry` / `status` / `event` / `report`
- 例：`smartpatrol.task.status`

## 2. 统一消息包裹格式（Envelope）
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
字段说明：
- `eventId`：全局唯一 ID，便于幂等与回放
- `eventType`：事件类型枚举
- `occurredAt`：事件发生时间（UTC）
- `tenantId` / `projectId`：多租户隔离
- `source`：事件来源（cloud-adapter / platform / device）
- `version`：消息版本号（向前兼容）
- `payload`：业务内容

## 3. Topic 列表与分区策略

| Topic | 说明 | Key | 分区建议 | 保留时间 |
| --- | --- | --- | --- | --- |
| `smartpatrol.device.telemetry` | 设备遥测上报 | `deviceId` | 6~12 | 3~7 天 |
| `smartpatrol.device.status` | 设备状态变更 | `deviceId` | 6~12 | 7~30 天 |
| `smartpatrol.task.status` | 任务状态流转 | `taskId` | 6~12 | 30 天 |
| `smartpatrol.alert.event` | 告警事件流 | `targetId` | 6~12 | 30~90 天 |
| `smartpatrol.media.event` | 媒体上传/回调 | `mediaId` | 3~6 | 30 天 |
| `smartpatrol.algorithm.alert` | 算法告警事件 | `instanceId` | 3~6 | 30 天 |
| `smartpatrol.audit.event` | 操作/登录审计 | `operatorId` | 3~6 | 90 天 |

## 4. 典型 payload 结构

### 4.1 设备遥测（device.telemetry）
```json
{
  "deviceId": 1001,
  "taskId": 2001,
  "latitude": 30.123456,
  "longitude": 120.123456,
  "altitude": 85.5,
  "batteryLevel": 76,
  "reportedAt": "2026-01-27T12:00:00Z"
}
```

### 4.2 任务状态（task.status）
```json
{
  "taskId": 2001,
  "status": "RUNNING",
  "stage": "TAKEOFF",
  "message": "任务开始执行",
  "reportedAt": "2026-01-27T12:00:00Z"
}
```

### 4.3 告警事件（alert.event）
```json
{
  "alertId": 9001,
  "targetType": "DEVICE",
  "targetId": 1001,
  "level": "HIGH",
  "reason": "电量过低",
  "reportedAt": "2026-01-27T12:00:00Z"
}
```

## 5. 兼容与演进
- 新增字段必须可选，保持旧消费者可解析
- 重大变更通过 `version` 升级或新增 topic
- 统一使用 JSON（UTF-8），避免二进制耦合

## 6. 错误处理与回放
- 失败消费事件进入 `smartpatrol.dlq.<topic>`（同分区）
- 允许基于 `eventId` 幂等处理
- 回放需控制速率，避免挤压实时消费
