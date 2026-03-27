# 任务管理详细拆解

本文档对“任务管理”做更细的业务拆解、字段字典与接口示例，便于前后端实现。

## 1. 任务生命周期与状态
建议状态流转：
- `pending` 待执行
- `running` 执行中
- `paused` 已暂停
- `completed` 已完成
- `failed` 失败
- `canceled` 已取消
- `suspended` 已挂起（人工或系统挂起）
- `urgent` 紧急任务标记（属性，不是状态）

规则建议：
- 计划生成任务默认 `pending`
- `pending` → `running` → `completed/failed`
- `running` 可 `paused`，可恢复为 `running`
- `pending/running` 可 `canceled`
- `suspended` 只能由有权限用户恢复为 `pending/running`

## 1.1 任务启动前置校验（飞行安全）
启动任务前进行 Flysafe 安全校验：
- 若最近一次 `unlock_license_list` 返回 `consistence=false`，禁止启动任务
- 若存在 `enabled=true` 且已过期的解禁证书，禁止启动任务
- 设备未同步到 Flysafe 配置时默认允许启动（可通过配置改为强制要求）

自定义飞行区冲突检测：
- 可配置要求自定义飞行区已同步（`mqtt.flight-area.precheck.require-sync=true` 时，未同步则禁止启动）
- 若近期检测到飞行器处于自定义飞行区内（`is_in_area=true`），禁止启动任务

网关 SN 解析规则：
- 优先从资产台账 `fleet_device_asset` 里匹配 `device_sn=设备序列号` 获取 `gateway_sn`
- 若未找到资产信息，则回退为设备序列号本身作为 `gateway_sn`

## 2. 任务关联关系
- 任务与计划：多对一（`planId`）
- 任务与航线：一对一（`routeId`）
- 任务与设备：一对一（`deviceId`）
- 任务与飞手：一对一（`pilotId`）
- 任务与项目/区域：一对一（`projectId`、`regionId`）

## 3. 字段字典（核心）
任务基础：
- `taskId`：任务 ID
- `name`：任务名称
- `status`：状态
- `urgent`：是否紧急（true/false）
- `planId`：来源计划
- `routeId`：航线 ID
- `deviceId`：设备 ID
- `pilotId`：飞手 ID
- `startAt`：开始时间
- `endAt`：结束时间
- `progress`：进度（0-100）
- `result`：结果摘要

执行记录：
- `recordId`：记录 ID
- `taskId`：任务 ID
- `event`：事件类型
- `message`：事件描述
- `createdAt`：事件时间

## 4. 接口请求/响应示例

### 4.1 任务列表
`GET /api/tasks?status=&planId=&keyword=&page=`

响应示例：
```json
{
  "items": [
    {
      "taskId": "t_1001",
      "name": "巡检任务-001",
      "status": "running",
      "planId": "pl_1001",
      "routeId": "rt_001",
      "deviceId": "d_001",
      "pilotId": "u_1001",
      "progress": 35
    }
  ],
  "page": 1,
  "pageSize": 20,
  "total": 1
}
```

### 4.2 任务详情
`GET /api/tasks/{taskId}`

响应示例：
```json
{
  "taskId": "t_1001",
  "name": "巡检任务-001",
  "status": "running",
  "planId": "pl_1001",
  "routeId": "rt_001",
  "deviceId": "d_001",
  "pilotId": "u_1001",
  "startAt": "2026-01-10T08:00:00+08:00",
  "progress": 35
}
```

### 4.3 任务取消
`POST /api/tasks/{taskId}/cancel`

响应示例：
```json
{
  "taskId": "t_1001",
  "status": "canceled"
}
```

### 4.4 任务重试
`POST /api/tasks/{taskId}/retry`

响应示例：
```json
{
  "taskId": "t_1001",
  "status": "pending"
}
```

### 4.5 任务挂起/恢复
`POST /api/tasks/{taskId}/suspend`

`POST /api/tasks/{taskId}/resume`

### 4.6 紧急任务标记
`POST /api/tasks/{taskId}/urgent`

请求示例：
```json
{
  "urgent": true,
  "reason": "突发巡检"
}
```

## 5. 前端交互要点
- 列表筛选：状态/计划/关键字
- 详情展示：设备/飞手/航线信息
- 状态操作：取消/重试需二次确认
- 事件记录：列表与详情联动

## 6. 异常与校验
- 已完成/已取消任务不可重试
- 取消失败提示原因并刷新状态
- 轨迹缺失时提示无数据
- 紧急任务优先级提示（置顶/高亮）
- 挂起任务不可继续下发指令

## 7. 验收要点
- 任务状态流转正确
- 取消/重试状态正确
- 任务与计划关联一致
- 挂起/恢复状态准确
- 紧急标记可追溯

## 8. 回放数据结构（建议）
回放数据用于轨迹与遥测同步展示，建议分为“轨迹点”和“遥测点”两类。

轨迹点字段：
- `timestamp`：毫秒时间戳
- `lat` `lng`：经纬度
- `altitude`：高度
- `speed`：速度
- `heading`：航向

遥测点字段：
- `timestamp`：毫秒时间戳
- `battery`：电量
- `signal`：信号强度
- `payloadStatus`：载荷状态
- `temp`：温度（可选）

响应示例：
```json
{
  "taskId": "t_1001",
  "track": [
    { "timestamp": 1768051200000, "lat": 31.23, "lng": 121.47, "altitude": 120, "speed": 8 }
  ],
  "telemetry": [
    { "timestamp": 1768051200000, "battery": 78, "signal": 95 }
  ]
}
```

## 9. 状态流转与权限矩阵（建议）
状态流转约束：
- `pending` 才可取消
- `running` 可暂停/取消
- `paused` 可恢复/取消
- `completed/failed/canceled` 只读
- `suspended` 只可恢复或取消

权限矩阵（示例）：
- 任务查看：`task.view`
- 任务取消：`task.cancel`
- 任务重试：`task.retry`
- 任务暂停/恢复：`task.pause` `task.resume`
- 任务挂起/恢复：`task.suspend` `task.resume`
- 紧急任务标记：`task.urgent`

## 10. 审计日志结构（建议）
任务操作记录建议字段：
- `auditId` `taskId` `operatorId`
- `action`（`cancel`/`retry`/`pause`/`resume`）
- `beforeStatus` `afterStatus`
- `reason` `createdAt`

紧急/挂起示例：
```json
{
  "auditId": "a_002",
  "taskId": "t_1001",
  "operatorId": "u_001",
  "action": "suspend",
  "beforeStatus": "running",
  "afterStatus": "suspended",
  "reason": "气象异常",
  "createdAt": "2026-01-10T09:30:00+08:00"
}
```

日志响应示例：
```json
{
  "items": [
    {
      "auditId": "a_001",
      "taskId": "t_1001",
      "operatorId": "u_001",
      "action": "cancel",
      "beforeStatus": "running",
      "afterStatus": "canceled",
      "reason": "异常天气",
      "createdAt": "2026-01-10T09:00:00+08:00"
    }
  ]
}
```
