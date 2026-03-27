# 前后端架构文档（当前实现版）

本文档基于当前代码仓库的**实际实现**与**MVP 目标**整理，覆盖前端、后端、数据模型、接口与部署方式，便于快速理解现有架构设计与下一步扩展方向。

---

## 1. 目标与范围
- 支撑 MVP 闭环：登录 → 设备 → 计划 → 任务 → 监控（状态 + 简易遥测）
- 兼容 DJI Cloud API 后续接入（设备/任务/遥测/媒体）
- 前后端分离，接口统一返回结构，易于联调

---

## 2. 前端架构（Vue3 + Pinia）

### 2.1 目录结构（核心）
```
frontend/src/
  main.ts               # 应用入口
  App.vue
  router/
    index.ts            # 路由定义
    guards.ts           # 鉴权/权限守卫
  stores/
    auth.ts             # 登录态/权限
  services/
    api.ts              # Axios 实例
    ws.ts               # WebSocket 客户端
  views/
    Login.vue
    Dashboard.vue
    Forbidden.vue
    NotFound.vue
  layouts/
    AppShell.vue
  components/
    StateLoading.vue
    StateError.vue
    StateEmpty.vue
```

### 2.2 路由与权限
- 路由统一注册在 `router/index.ts`
- `guards.ts` 使用 Pinia `auth` store 判断：
  - 未登录 → 跳转 `/login`
  - 无权限 → 跳转 `/403`

### 2.3 状态管理（Pinia）
`stores/auth.ts` 维护：
- `token`、`user`、`permissions`
- `setSession / clearSession / hasPermission`
- 本地持久化：`localStorage`

### 2.4 API 调用（Axios）
`services/api.ts`：
- 默认 `baseURL = VITE_API_BASE_URL ?? "/api"`
- 请求拦截器注入 `Authorization: Bearer <token>`
- 响应统一判断 `success === false` 则抛错

### 2.5 WebSocket
`services/ws.ts`：
- 简单重连机制（2s）
- 事件分发：`{ event, data }`
> 注意：后端当前 WS 广播消息结构为 `{ type, data }`，需前端对齐或后端调整。

---

## 3. 后端架构（Spring Boot 3 + MyBatis-Plus）

### 3.1 模块结构
```
backend/platform/src/main/java/com/smartpatrol/
  auth/        # 登录与权限
  fleet/       # 设备模块
  plan/        # 计划模块
  task/        # 任务模块
  telemetry/   # 遥测模块
  alert/ media/ report/ mission/
  shared/      # 统一响应、异常、鉴权、WS
```

### 3.2 分层设计
- **api**：Controller + DTO
- **application**：Service（业务编排）
- **domain**：实体 + 状态枚举
- **infrastructure**：Mapper（MyBatis-Plus）

### 3.3 统一响应与异常
`shared/api/ApiResponse`：
- `{ success, data, code, message, detail }`

`shared/api/GlobalExceptionHandler`：
- 统一处理参数错误、业务异常与未知异常

### 3.4 认证
`auth/api/AuthController`：
- `POST /api/auth/login`
- `POST /api/auth/logout`
- `GET /api/auth/me`

### 3.5 设备（fleet）
实体：`fleet/domain/Device`
接口：
- `GET /api/devices`
- `GET /api/devices/{id}`
- `POST /api/devices`
  - 可选参数：`page/size/status/keyword`

### 3.6 计划（plan）
实体：`plan/domain/Plan`
状态：`DRAFT -> SUBMITTED -> APPROVED`
接口：
- `GET /api/plans`
- `GET /api/plans/{id}`
- `POST /api/plans`
- `POST /api/plans/{id}/submit`
- `POST /api/plans/{id}/approve`
  - 可选参数：`page/size/status/deviceId`
> approve 会自动生成任务

### 3.7 任务（task）
实体：`task/domain/Task`
状态：`CREATED -> RUNNING -> COMPLETED/CANCELLED`
接口：
- `GET /api/tasks`
- `GET /api/tasks/{id}`
- `POST /api/tasks/{id}/start`
- `POST /api/tasks/{id}/cancel`
- `POST /api/tasks/{id}/complete`
  - 可选参数：`page/size/status/planId/deviceId`

### 3.8 遥测（telemetry）
实体：`telemetry/domain/TelemetryRecord`
接口：
- `GET /api/tasks/{id}/telemetry/latest`
- `GET /api/tasks/{id}/telemetry/track?limit=100`
- `POST /api/tasks/{id}/telemetry`（写入并广播）

### 3.9 WebSocket（任务/遥测推送）
`/ws/tasks` 推送：
- `task.status`：任务状态变化
- `telemetry.latest`：最新遥测
> 当前消息格式：`{ type, data }`

---

## 4. MVP 数据模型（当前）

| 表 | 说明 |
|---|---|
| fleet_device | 设备基础信息 |
| plan | 计划信息 |
| task | 任务信息 |
| telemetry_record | 简易遥测记录 |

初始化脚本：`docker/init/01-mvp-schema.sql`

---

## 5. 关键流程

### 5.1 计划 → 任务
1. 创建计划（DRAFT）
2. 提交计划（SUBMITTED）
3. 审批计划（APPROVED） → 创建任务（CREATED）

### 5.2 任务执行
1. 任务开始（RUNNING）
2. 任务结束（COMPLETED）或取消（CANCELLED）

### 5.3 监控
1. WebSocket 接收 `task.status`
2. 轮询或推送 `telemetry.latest`

---

## 6. 部署与运行

### 6.1 Docker Compose
最小闭环：
```bash
docker compose -f docker-compose.mini.yml up -d
```

完整环境：
```bash
docker compose -f docker-compose.full.yml up -d
```

### 6.2 Dockerfile
- 后端：`backend/platform/Dockerfile`
- 前端：`frontend/Dockerfile`

---

## 7. 与 DJI Cloud API 的演进映射

| Cloud API 能力 | 对应模块 |
|---|---|
| 设备注册/心跳 | fleet |
| 任务下发/回执 | plan/task |
| 遥测推送 | telemetry |
| 直播/媒体 | media |

---

## 8. 当前待对齐事项
- WS 消息结构：前端期望 `{ event, data }`，后端发送 `{ type, data }`
- 数据库 schema 与实体命名需统一（MVP 用 `fleet_device/plan/task`）

---

## 9. 扩展建议
- 增加 WS 鉴权与订阅过滤（Sa-Token）
- 引入 Kafka 事件总线
- 引入 MinIO 媒体管理
- 引入 DJI Cloud API Adapter 层
