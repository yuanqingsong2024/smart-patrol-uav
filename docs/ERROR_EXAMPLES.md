# 模块化错误返回示例

本文档给出各模块典型错误返回示例。

## 1. 计划管理
```json
{ "code": 2001, "message": "Schedule conflict", "detail": "device d_001 busy" }
```

## 2. 任务管理
```json
{ "code": 3001, "message": "Task completed", "detail": "cannot cancel" }
```

## 3. 设备管理
```json
{ "code": 4002, "message": "Device bound", "detail": "already bound to airport a_001" }
```

## 4. 资源/媒体库
```json
{ "code": 5001, "message": "Preview failed", "detail": "signed url error" }
```

## 5. 通用权限
```json
{ "code": 1002, "message": "Forbidden", "detail": "permission denied" }
```
