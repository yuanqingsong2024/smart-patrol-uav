# 后端架构文档（MVP + Cloud API 演进）

本文档描述 smart-patrol-uav 后端的代码结构、模块边界与关键数据流，目标是支撑最小闭环系统，并可平滑演进到 DJI Cloud API 接入。

## 1. 架构目标
- 支撑 MVP 闭环：登录 → 设备 → 计划 → 任务 → 监控（简易遥测）
- 保持模块化：领域模型与 API 边界清晰，便于接入 DJI Cloud API
- 易扩展：后续可引入 MQ/WS/AI/媒体服务而不破坏核心结构

## 2. 项目结构
```
backend/
  platform/
    src/main/java/com/smartpatrol/
      auth/
      fleet/
      plan/
      task/
      telemetry/
      alert/
      media/
      mission/
      report/
      shared/
```

## 3. 分层设计

### 3.1 API 层（Controller）
- 统一 URL 前缀：`/api/*`
- 负责参数校验、入参 DTO、出参 DTO、返回 ApiResponse
- 示例：
  - `auth/api/AuthController`
  - `fleet/api/DeviceController`
  - `plan/api/PlanController`
  - `task/api/TaskController`
  - `telemetry/api/TaskTelemetryController`

### 3.2 应用层（Service）
- 业务编排、状态机规则、事务控制
- 示例：
  - `plan/application/PlanService`：计划状态流转并触发任务创建
  - `task/application/TaskService`：任务启动/取消/完成
  - `telemetry/application/TelemetryService`：最新遥测/轨迹查询

### 3.3 领域层（Domain）
- 领域模型与状态枚举
- 示例：
  - `plan/domain/Plan`, `PlanStatus`
  - `task/domain/Task`, `TaskStatus`
  - `fleet/domain/Device`, `DeviceStatus`
  - `telemetry/domain/TelemetryRecord`

### 3.4 基础设施层（Mapper）
- MyBatis-Plus Mapper 封装
- 示例：
  - `fleet/infrastructure/DeviceMapper`
  - `plan/infrastructure/PlanMapper`
  - `task/infrastructure/TaskMapper`
  - `telemetry/infrastructure/TelemetryMapper`

### 3.5 共享层（Shared）
- 统一异常/响应/权限
- 示例：
  - `shared/api/ApiResponse`
  - `shared/api/GlobalExceptionHandler`
  - `shared/error/ErrorCode`, `ApiException`
  - `shared/auth/SaTokenConfiguration`

## 4. 核心模块说明（MVP）

### 4.1 认证模块（auth）
- 登录、登出、当前用户
- 使用 Sa-Token 生成 token 并返回权限列表

### 4.2 设备模块（fleet）
- 设备 CRUD（MVP 只用到列表/详情/创建）
- 设备状态与电量用于任务监控面板展示

### 4.3 计划模块（plan）
- 计划创建 → 提交 → 审批
- 审批成功自动生成任务

### 4.4 任务模块（task）
- 任务创建、启动、取消、完成
- 任务状态作为监控页主状态来源

### 4.5 遥测模块（telemetry）
- `latest`：拉取最新遥测
- `track`：按 task 读取简易轨迹

## 5. MVP 接口清单

### 认证
- `POST /api/auth/login`
- `POST /api/auth/logout`
- `GET /api/auth/me`

### 设备
- `GET /api/devices`
- `GET /api/devices/{id}`
- `POST /api/devices`

### 计划
- `GET /api/plans`
- `GET /api/plans/{id}`
- `POST /api/plans`
- `POST /api/plans/{id}/submit`
- `POST /api/plans/{id}/approve`

### 任务
- `GET /api/tasks`
- `GET /api/tasks/{id}`
- `POST /api/tasks/{id}/start`
- `POST /api/tasks/{id}/cancel`
- `POST /api/tasks/{id}/complete`

### 遥测
- `GET /api/tasks/{id}/telemetry/latest`
- `GET /api/tasks/{id}/telemetry/track?limit=100`

## 6. 状态流转

### 计划状态
```
DRAFT -> SUBMITTED -> APPROVED
              \-> REJECTED (预留)
```

### 任务状态
```
CREATED -> RUNNING -> COMPLETED
   |          \-> FAILED (预留)
   \-> CANCELLED
```

## 7. 数据库设计（MVP）
- `fleet_device`
- `plan`
- `task`
- `telemetry_record`

MVP 初始化脚本：`docker/init/01-mvp-schema.sql`

## 8. 与 Cloud API 的映射点（演进）
- 设备注册/心跳 → `fleet_device` 状态同步
- 任务下发/回执 → `task` 状态机
- 遥测消息 → `telemetry_record`
- 直播/媒体索引 → `media` 模块扩展

## 9. 运维与部署
- `docker-compose.yml` 提供 Postgres/Redis/Backend/Frontend 组合
- Backend 使用 `backend/platform/Dockerfile`
- Frontend 使用 `frontend/Dockerfile`

## 10. 约定与规范
- Controller 返回统一 `ApiResponse`
- 状态机不允许非法状态跳转（抛出 `ApiException`）
- DTO 与 Domain 分离，避免直接暴露实体
