# 人员设备详细拆解

本文档补充飞手证照、分配规则与字段示例。

## 1. 证照模型（建议）
- `licenseNo`：证照编号
- `licenseType`：证照类型
- `validFrom` `validTo`：有效期
- `status`：`valid` | `expired` | `suspended`

规则：
- 证照过期不可分配关键任务
- 暂停状态不可分配任何任务

## 2. 分配规则（建议）
- 同一飞手同一时间窗只能执行一个任务
- 分配需校验证照状态与设备可用性
- 分配记录需可追溯（谁/何时/分配给哪个任务）

## 3. 字段字典
飞手：
- `pilotId` `name` `status`
- `licenseNo` `licenseType` `validTo`

分配：
- `assignmentId` `pilotId` `taskId` `deviceId`
- `startAt` `endAt` `status`

飞行履历：
- `recordId` `pilotId` `taskId`
- `deviceId` `routeId`
- `startAt` `endAt`
- `flightTime`（分钟）
- `flightDistance`（公里）
- `result`（`completed`/`failed`/`canceled`）

统计口径（建议）：
- `flightCount`：完成任务次数（`result=completed`）
- `flightTimeTotal`：飞行时长合计（分钟）
- `flightDistanceTotal`：飞行里程合计（公里）
- `taskCompletionRate`：`completed/total`

## 4. 接口示例

### 4.1 飞手详情
`GET /api/pilots/{pilotId}`
```json
{
  "pilotId": "p_001",
  "name": "张三",
  "status": "available",
  "licenseNo": "L-001",
  "licenseType": "A",
  "validTo": "2026-12-31"
}
```

### 4.2 分配任务
`POST /api/pilots/{pilotId}/assignments`
```json
{
  "taskId": "t_001",
  "deviceId": "d_001",
  "startAt": "2026-01-10T08:00:00+08:00",
  "endAt": "2026-01-10T10:00:00+08:00"
}
```

### 4.3 飞行履历
`GET /api/pilots/{pilotId}/flight-records?startAt=&endAt=&page=`

响应示例：
```json
{
  "items": [
    {
      "recordId": "fr_001",
      "pilotId": "p_001",
      "taskId": "t_1001",
      "deviceId": "d_001",
      "routeId": "rt_001",
      "startAt": "2026-01-10T08:00:00+08:00",
      "endAt": "2026-01-10T10:00:00+08:00",
      "flightTime": 120,
      "flightDistance": 35.6,
      "result": "completed"
    }
  ],
  "page": 1,
  "pageSize": 20,
  "total": 1
}
```

### 4.4 飞手统计
`GET /api/pilots/{pilotId}/stats?startAt=&endAt=`

响应示例：
```json
{
  "flightCount": 12,
  "flightTimeTotal": 680,
  "flightDistanceTotal": 210.5,
  "taskCompletionRate": 0.92
}
```

## 5. 验收要点
- 证照状态提示准确
- 分配冲突提示正确
- 分配记录可追溯
- 飞行履历与任务记录一致
- 统计口径与筛选范围一致
