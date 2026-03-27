# 接口响应示例与字段字典（全模块）

本文档补充全模块接口响应示例与核心字段字典，便于前后端对齐。

## 0. 通用约定

### 0.1 通用响应结构
```json
{
  "code": 0,
  "message": "ok",
  "data": {}
}
```

### 0.2 分页结构
```json
{
  "items": [],
  "page": 1,
  "pageSize": 20,
  "total": 0
}
```

### 0.3 通用字段字典
- `id`：资源唯一标识
- `name`：名称
- `status`：状态
- `createdAt` `updatedAt`：创建/更新时间

## 1. 登录/系统界面

字段字典：
- `token`：登录令牌（Sa-Token）
- `user`：用户对象
- `permissions`：权限列表

登录响应示例：
```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "token": "satoken_xxx",
    "user": { "userId": "u_001", "name": "admin", "roles": ["admin"] },
    "permissions": ["dashboard.view", "task.manage"]
  }
}
```

## 2. 首页大屏

字段字典：
- `summary`：总览指标
- `tasks`：任务概览
- `devices`：设备概览
- `alerts`：告警概览
- `trends`：趋势数据

总览示例：
```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "summary": { "taskTotal": 120, "onlineDevice": 32, "alertTotal": 5 }
  }
}
```

## 3. 设备管理

字段字典：
- `deviceId` `model` `sn` `status` `airportId`
- `airportId` `name` `location` `status`
- `vendorId` `name` `contact`

设备列表示例：
```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "items": [
      { "deviceId": "d_001", "model": "DJI-X", "sn": "SN001", "status": "online" }
    ],
    "page": 1,
    "pageSize": 20,
    "total": 1
  }
}
```

## 4. 人员设备

字段字典：
- `pilotId` `name` `licenseNo` `status`
- `assignmentId` `pilotId` `taskId` `deviceId`

飞手详情示例：
```json
{
  "code": 0,
  "message": "ok",
  "data": { "pilotId": "p_001", "name": "张三", "licenseNo": "L-001", "status": "available" }
}
```

## 5. 计划管理

字段字典：
- `planId` `name` `status` `scheduleRule`
- `approvalId` `result` `reason`

计划详情示例：
```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "planId": "pl_001",
    "name": "日常巡检",
    "status": "approved",
    "scheduleRule": { "frequency": "weekly", "daysOfWeek": [1,3,5] }
  }
}
```

## 6. 任务管理

字段字典：
- `taskId` `status` `planId` `routeId` `deviceId` `pilotId` `progress`
- `recordId` `event` `message`

任务列表示例：
```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "items": [
      { "taskId": "t_001", "status": "running", "planId": "pl_001", "progress": 40 }
    ],
    "page": 1,
    "pageSize": 20,
    "total": 1
  }
}
```

## 7. 航线预演

字段字典：
- `routeId` `name` `type`
- `waypoints`：航点列表
- `totalDistance` `totalTime` `batteryUsage` `riskList`

预演结果示例：
```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "routeId": "rt_001",
    "totalDistance": 1200,
    "totalTime": 900,
    "batteryUsage": 35,
    "riskList": []
  }
}
```

## 8. 任务监控/虚拟座舱（实时）

字段字典：
- `telemetry`：遥测数据
- `streams`：视频流列表

遥测事件示例（ws）：
```json
{
  "event": "telemetry_update",
  "data": {
    "taskId": "t_001",
    "lat": 31.23,
    "lng": 121.47,
    "altitude": 120,
    "battery": 78
  }
}
```

## 9. 资源/媒体库管理

字段字典：
- `mediaId` `type` `name` `size` `url`
- `previewUrl` `expiresAt`

资源详情示例：
```json
{
  "code": 0,
  "message": "ok",
  "data": { "mediaId": "m_001", "type": "image", "name": "img.png", "size": 1024 }
}
```

## 10. 客户管理

字段字典：
- `customerId` `name` `status` `contact`
- `requestId` `customerId` `priority` `status`

客户列表示例：
```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "items": [
      { "customerId": "c_001", "name": "客户A", "status": "active" }
    ],
    "page": 1,
    "pageSize": 20,
    "total": 1
  }
}
```

## 11. 系统管理

字段字典：
- `orgId` `name` `parentId`
- `projectId` `name` `status`
- `userId` `name` `status` `roleIds`
- `roleId` `name` `permissions`

用户列表示例：
```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "items": [
      { "userId": "u_001", "name": "admin", "status": "enabled", "roleIds": ["r_admin"] }
    ],
    "page": 1,
    "pageSize": 20,
    "total": 1
  }
}
```

## 12. 个人中心

字段字典：
- `messageId` `title` `status` `createdAt`
- `profile`：个人信息对象

消息列表示例：
```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "items": [
      { "messageId": "msg_001", "title": "系统通知", "status": "unread" }
    ],
    "page": 1,
    "pageSize": 20,
    "total": 1
  }
}
```

## 13. 算法管理

字段字典：
- `algoId` `name` `version` `status`
- `params`：配置参数对象

算法详情示例：
```json
{
  "code": 0,
  "message": "ok",
  "data": { "algoId": "a_001", "name": "目标检测", "version": "v1.0", "status": "enabled" }
}
```

另见更多接口响应示例：`docs/API_RESPONSES_DETAIL.md`
