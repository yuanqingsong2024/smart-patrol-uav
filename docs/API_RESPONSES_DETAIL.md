# 接口响应示例（模块更详细）

本文档补充更细的接口响应示例，覆盖核心模块关键接口。

## 1. 设备管理

### 1.1 飞行器详情
`GET /api/devices/{deviceId}`
```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "deviceId": "d_001",
    "sn": "SN001",
    "model": "DJI-X",
    "status": "online",
    "battery": 78,
    "signal": 90,
    "airportId": "a_001",
    "lastSeenAt": "2026-01-10T09:00:00+08:00"
  }
}
```

## 2. 计划管理

### 2.1 计划列表
`GET /api/plans?status=&page=`
```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "items": [
      { "planId": "pl_001", "name": "日常巡检", "status": "approved" }
    ],
    "page": 1,
    "pageSize": 20,
    "total": 1
  }
}
```

## 3. 任务管理

### 3.1 任务详情
`GET /api/tasks/{taskId}`
```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "taskId": "t_001",
    "status": "running",
    "planId": "pl_001",
    "routeId": "rt_001",
    "deviceId": "d_001",
    "pilotId": "p_001",
    "progress": 40
  }
}
```

## 4. 资源/媒体库

### 4.1 资源列表
`GET /api/media?type=&page=`
```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "items": [
      { "mediaId": "m_001", "type": "video", "name": "flight.mp4", "size": 10485760 }
    ],
    "page": 1,
    "pageSize": 20,
    "total": 1
  }
}
```

## 5. 客户管理

### 5.1 客户详情
`GET /api/customers/{customerId}`
```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "customerId": "c_001",
    "name": "客户A",
    "status": "active",
    "contact": "李四",
    "phone": "13800000000"
  }
}
```

## 6. 系统管理

### 6.1 用户列表
`GET /api/users?status=&page=`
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

## 7. 个人中心

### 7.1 消息详情
`GET /api/messages/{messageId}`
```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "messageId": "msg_001",
    "title": "系统通知",
    "content": "任务已完成",
    "status": "unread"
  }
}
```
