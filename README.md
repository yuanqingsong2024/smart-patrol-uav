# 智巡低空巡查平台（Smart Patrol Low-Altitude Platform）

这是一个面向 DJI 生态的低空巡查平台，当前仓库提供了完整的前后端工程、Docker 编排、部署脚本与交付文档，覆盖设备管理、巡检计划与任务执行、任务监控、媒体管理、告警统计、报表分析以及系统管理等能力。

## 1. 项目概览

项目采用前后端分离架构：

- **前端**：Vue 3 + Vite + Pinia + Vue Router
- **后端**：Spring Boot 3 + MyBatis-Plus + Sa-Token + WebSocket
- **基础依赖**：PostgreSQL、Redis
- **扩展依赖（full 模式）**：Kafka、MinIO
- **外部接入**：支持通过 HTTP / MQTT 与 DJI Cloud API 对接，默认需按环境变量显式开启

从当前仓库代码与编排文件看，项目重点不是单一的“无人机展示页”，而是一套面向低空巡检业务的业务平台，包含从设备资产、计划编排、任务执行、实时监控到媒体与报表闭环的完整链路。

## 2. 当前仓库已实现的核心能力

### 2.1 认证与权限
- 登录、登出、获取当前登录态
- 前端路由鉴权与页面级权限控制
- 个人中心、消息查看、密码修改

### 2.2 首页总览与态势展示
- 首页总览指标、趋势、设备统计、告警摘要
- 地图态势点位展示
- 通过 WebSocket 接收实时任务事件与遥测变化

### 2.3 设备与机场管理
- 飞行器管理
- 机场 / Dock 管理
- 厂商管理
- 设备绑定
- 维保计划与问题反馈
- 多 Dock 状态与分配能力

### 2.4 航线、计划与任务管理
- 航线列表与详情
- 巡检计划管理、调度预览、提交与审批
- 任务列表、任务生命周期控制
- 任务派发、航线上传、执行、取消、状态回执

### 2.5 任务监控与实时遥测
- 任务监控页集中展示视频流、遥测、事件日志、指令回执
- 后端支持任务遥测汇总与实时广播
- 通过 WebSocket 提供订阅、恢复、心跳等实时能力

### 2.6 视频直播与远程控制
- 直播会话启停、质量切换、镜头与协议能力管理
- DRC 远程控制会话与指令通道

### 2.7 媒体资源管理
- 媒体列表、预览、删除
- 上传凭证、上传回调
- 媒体流与预览访问能力

### 2.8 算法、告警、报表与统计
- 算法实例、算法库、告警模板管理
- 算法心跳、健康状态、异常告警推送
- 告警汇总与聚合统计
- 报表趋势、排行榜、巡检报告与导出
- Statistics 页面用于经营/统计视角的数据展示

### 2.9 客户、人员与系统管理
- 客户信息与客户需求管理
- 飞手管理与飞行记录
- 组织、用户、角色、审计日志管理

## 3. 前端模块概览

前端实际路由位于 `frontend/src/router/index.ts`，当前已落地的一级模块包括：

- `/`：首页总览
- `/devices`：设备管理
- `/routes`：航线管理
- `/missions`：计划与任务管理
- `/media`：媒体资源库
- `/customers`：客户管理
- `/personnel`：人员管理
- `/system`：系统管理
- `/algorithms`：算法管理
- `/reports`：报表
- `/statistics`：统计分析
- `/profile`：个人中心

这意味着 README 不应再只停留在“设备 / 任务 / 遥测 / AI / 报表”五个泛化模块，而应理解为一个带后台管理属性的完整业务平台。

## 4. 后端能力概览

后端主工程位于 `backend/platform`，从当前控制器与配置可确认已覆盖以下业务域：

- `auth`：认证鉴权
- `dashboard`：首页总览
- `fleet` / `dock`：设备与 Dock 管理
- `route` / `plan` / `task` / `mission`：航线、计划、任务与调度
- `telemetry` / `live` / `drc`：遥测、直播、远程控制
- `media`：媒体管理
- `algorithm` / `alert` / `report`：算法、告警、报表
- `customer` / `personnel` / `system` / `profile` / `audit`：后台业务管理
- `cloud` / `mqtt`：DJI Cloud 对接与 MQTT 调试能力

此外，后端启用了：

- `Actuator` 健康检查
- `Redis` 缓存与状态能力
- `WebSocket` 实时网关
- `Sa-Token` 登录态管理
- `Kafka`（在 full 模式下配套）

## 5. 目录结构

```text
smart-patrol-uav/
├─ backend/                # Spring Boot 后端工程
│  ├─ pom.xml
│  └─ platform/            # 主业务模块
├─ frontend/               # Vue 3 前端工程
├─ docker/                 # 初始化 SQL 与镜像相关资源
├─ docs/                   # 交付、部署、模块说明与专题文档
├─ scripts/                # 一键部署、检查、smoke、清理脚本
├─ docker-compose.mini.yml # 最小运行模式
├─ docker-compose.full.yml # 完整运行模式
├─ package.json            # 根目录运维脚本入口
├─ .env.dji.example        # DJI Cloud API 环境变量示例
└─ README.md
```

## 6. 运行模式

### 6.1 mini 模式
用于快速拉起最小闭环：

- PostgreSQL
- Redis
- backend
- frontend

适合首次接手项目、接口联调、页面走查。

### 6.2 full 模式
在 mini 基础上额外提供：

- Kafka
- MinIO

适合更完整的联调与媒体、消息相关场景验证。

## 7. 快速开始

推荐先阅读：`docs/QUICK_START.md`

如果你希望使用仓库默认入口直接拉起环境，可在项目根目录执行：

```bash
# 最小模式：部署 + 检查 + smoke
npm run ops:run:mini

# 完整模式：部署 + 检查 + smoke
npm run ops:run:full

# 仅健康检查
npm run ops:check

# 仅 smoke 验收
npm run ops:smoke

# 清理环境（保留卷）
npm run ops:cleanup
```

Windows PowerShell 同样可直接执行以上命令。

## 8. 默认访问地址

- 前端：`http://localhost:15173`
- 后端：`http://localhost:18080`
- 健康检查：`http://localhost:18080/actuator/health`
- MinIO 控制台（full 模式）：`http://localhost:19001`

## 9. 开发与验证

### 9.1 后端

```bash
mvn -f backend/pom.xml -pl platform -am test
```

### 9.2 前端

```bash
cd frontend
npm ci
npm run lint
npm run build
```

### 9.3 前端页面专项验收

如果你要验证 Statistics 页面在“项目 / 区域接口返回空数组”时的空态提示与筛选禁用态，可执行：

```bash
cd frontend
npm run verify:statistics-empty-hints
```

预期输出示例：

```text
{'project_hint_visible': True, 'org_hint_visible': True, 'project_select_disabled': True, 'org_select_disabled': True}
```

## 10. DJI 接入说明

仓库提供了 `.env.dji.example` 作为 DJI Cloud API 接入示例，包含：

- `DJI_APP_ID`
- `DJI_APP_KEY`
- `DJI_APP_SECRET`
- `DJI_APP_LICENSE`
- `DJI_HTTP_BASE_URL`
- `DJI_MQTT_*`

需要注意：

1. 当前仓库默认部署并不会自动启用 DJI 云端接入。
2. 相关能力依赖环境变量配置后开启。
3. 若要启用 MQTT 通道，需要提供 broker、client、用户名密码以及订阅 topic。

## 11. 推荐阅读顺序

- `docs/QUICK_START.md`：第一次接手项目时最值得先看
- `docs/DEPLOY_DOCKER.md`：部署细节
- `docs/LOGIN_TROUBLESHOOTING.md`：登录问题排查
- `docs/PROTOTYPE_PAGE_MAP.md`：前端页面与原型对照
- `docs/FEATURE_DESIGN.md` / `docs/SYSTEM_DETAIL.md`：系统与功能设计说明
- `docs/DB_SCHEMA.md`：数据库结构说明

## 12. 说明

本 README 仅描述当前仓库中可以通过代码、配置与编排文件直接验证的内容。若你看到其他专题文档中提及更多扩展能力，应优先以当前仓库实际实现和部署入口为准。
