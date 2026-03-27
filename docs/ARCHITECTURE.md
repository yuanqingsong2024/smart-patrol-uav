# 整体技术架构文档（细化版）

本文档基于当前项目结构与原型功能，给出完整技术架构、技术选型与模块设计。用于指导前后端开发与部署。

## 1. 目标与范围
- 支撑无人机智能巡检系统 2.0 的全业务流程
- 覆盖首页大屏、计划/任务、监控、航线预演、设备/人员、资源媒体、客户、系统管理、算法管理
- 支持实时遥测、视频流、告警与任务调度

## 2. 总体架构分层
1) **前端展示层**  
2) **业务服务层（核心后端）**  
3) **实时与事件层（MQ + WS）**  
4) **媒体与AI处理层**  
5) **数据存储层（DB/缓存/对象存储）**

## 3. 技术选型（建议）

### 3.1 前端
- 框架：**Vue3 + Vite**
- UI：**Element Plus / Ant Design Vue**
- 地图：**Mapbox / 高德 / 百度 / Leaflet（项目选型一致）**
- 图表：**ECharts**
- 实时通信：**WebSocket**

### 3.2 后端（核心业务）
- 框架：**Spring Boot 3**
- API：REST + WebSocket
- 安全：Sa-Token（Token）
- 文档：OpenAPI / Swagger
 - ORM：**MyBatis-Plus（当前实现）**
 - Spring Data JPA：未使用

### 3.3 实时与事件
- 消息队列：**Kafka / RocketMQ**
- 实时推送：**WebSocket**

### 3.4 数据存储
- 主库：**PostgreSQL**
- 时序扩展：**TimescaleDB**
- 缓存：**Redis**
- 媒体存储：**本地文件（默认）**，对象存储（MinIO/S3）为可选扩展

### 3.5 视频与AI
- 流媒体：**SRS / ZLMediaKit**
- AI 服务：**Python + FastAPI + ONNX/TensorFlow**

## 4. 模块与服务划分（基于原型）

### 4.1 前端模块
- 首页大屏
- 计划管理 / 任务管理
- 任务监控 / 虚拟座舱
- 航线预演
- 设备管理 / 人员设备
- 资源/媒体库
- 客户管理
- 系统管理
- 个人中心
- 算法管理

### 4.2 后端模块
- 设备服务（设备/机场/厂商/绑定）
- 任务服务（任务/轨迹/回放）
- 计划服务（排程/审核/任务生成）
- 航线服务（航线与预演）
- 媒体服务（上传/预览/索引）
- 客户服务
- 用户/权限服务
- 算法配置服务
- 告警与事件服务

## 4.3 当前实现的代码模块（MVP）
- auth：登录与权限（Sa-Token）
- fleet：设备列表/详情/创建
- plan：计划创建/提交/审批
- task：任务创建/启动/取消/完成
- telemetry：最新遥测/轨迹查询 + 简易写入
- shared：统一响应、异常、WS 推送

## 5. 关键数据流

### 5.1 任务执行链路
计划审核 → 排程生成 → 任务生成 → 下发设备 → 设备回传 → 任务状态更新

### 5.2 遥测链路
设备心跳/遥测 → MQ → 后端写入 TimescaleDB → WebSocket 推送前端

### 5.3 媒体链路
设备上传 → 后端落盘 → 入库索引 → 前端预览签名

## 6. 数据存储职责
- PostgreSQL：业务主数据
- TimescaleDB：遥测/轨迹/日志
- Redis：缓存与在线状态
- 本地文件存储：视频/图片/报告（对象存储为可选扩展）

## 7. 安全与权限
- Sa-Token 认证（详见 `docs/SA_TOKEN.md`）
- RBAC 权限控制（按钮级）
- 审计日志记录操作

## 8. 部署拓扑（v1.0 单节点）
- 前端静态资源：Nginx（单节点）
- 后端服务：Spring Boot（单节点）
- MQ：Kafka / RocketMQ（单节点）
- DB：PostgreSQL + TimescaleDB（单节点）
- Redis：单节点
- 本地存储：单节点（对象存储可选）
- SRS/ZLMediaKit：单节点

> v1.0 不做主从/集群部署，后续可按容量升级为集群模式。

### 8.1 Docker Compose 启动建议

最小闭环（推荐起步）：
```bash
docker compose -f docker-compose.mini.yml up -d
```

完整环境（含 Kafka/对象存储等）：
```bash
docker compose -f docker-compose.full.yml up -d
```

## 9. 当前实现的前后端结构概览（MVP）

### 9.1 前端（Vue3 + Pinia + Axios）
- 路由：`frontend/src/router`（含权限守卫）
- 状态：`frontend/src/stores/auth.ts`
- API：`frontend/src/services/api.ts`（Bearer Token）
- WS：`frontend/src/services/ws.ts`（简单重连）
- 视图：`frontend/src/views`（Login/Dashboard/403/404）

### 9.2 后端（Spring Boot 3 + MyBatis-Plus）
- Controller/Service/Domain/Mapper 分层
- 统一响应：`ApiResponse`
- 全局异常：`GlobalExceptionHandler`
- WS 推送：`/ws/tasks`（任务状态/遥测）

## 10. 核心接口清单（MVP）

### 认证
- `POST /api/auth/login`
- `POST /api/auth/logout`
- `GET /api/auth/me`

### 设备
- `GET /api/devices`
- `GET /api/devices/{id}`
- `POST /api/devices`
  - 可选参数：`page/size/status/keyword`

### 计划
- `GET /api/plans`
- `GET /api/plans/{id}`
- `POST /api/plans`
- `POST /api/plans/{id}/submit`
- `POST /api/plans/{id}/approve`
  - 可选参数：`page/size/status/deviceId`

### 任务
- `GET /api/tasks`
- `GET /api/tasks/{id}`
- `POST /api/tasks/{id}/start`
- `POST /api/tasks/{id}/cancel`
- `POST /api/tasks/{id}/complete`
  - 可选参数：`page/size/status/planId/deviceId`

### 遥测
- `GET /api/tasks/{id}/telemetry/latest`
- `GET /api/tasks/{id}/telemetry/track`
- `POST /api/tasks/{id}/telemetry`

## 11. 运维与监控
- API 性能监控：p95/p99
- WS 在线与断线率
- 任务失败率、设备在线率
- MQ 消息堆积监控
- 存储容量监控

## 12. 文档关联
详见 `docs/FEATURE_DESIGN.md` 与 `docs/DEVELOPMENT.md` 下相关链接文档。
