# 智巡低空巡查平台（Smart Patrol Low-Altitude Platform）

这是一个面向大疆无人机生态的低空巡查平台，支持 **DJI Dock 2 / Dock 3** 设备接入，提供任务调度、遥测展示、智能分析与告警闭环等功能。

## 项目简介

本项目实现了一个无人机智能巡查平台，通过集成 DJI Dock 设备与 AI 推理服务，提供全面的巡查任务管理、设备状态监控、实时遥测展示、告警与处置闭环功能。平台基于 Java（Spring Boot）实现，前端使用 Vue3，支持多终端协同（PC/移动端）。  
**核心能力：**
- 设备接入与资产管理
- 任务调度与执行状态管理
- 智能分析与告警推送（AI 识别）
- 媒体流与回放管理
- 数据统计与报表生成

## 功能模块

### 1. 设备管理（Fleet）
- 设备接入与注册
- 设备状态与实时监控
- 设备数据与任务关联

### 2. 任务管理（Mission）
- 任务创建与调度
- 任务执行状态回传
- 任务统计与管理

### 3. 遥测与态势（Telemetry）
- 实时遥测数据展示（位置、电量、状态）
- 任务轨迹回放与历史数据查询

### 4. 智能分析与告警（AI）
- AI 视频流分析与异常检测
- 基于规则与模型的告警推送
- 告警确认、处理与关闭

### 5. 报表与统计（Report）
- 数据统计：任务完成率、设备使用情况、告警统计等
- 可视化报表与趋势图

## 技术栈

- **Backend**: Spring Boot 3
- **Messaging**: Kafka / RocketMQ
- **Database**: PostgreSQL / TimescaleDB
- **AI**: Python (FastAPI + TensorFlow / ONNX)
- **Cloud API**: DJI Cloud API (MQTT / HTTP)

## 快速开始（Development）

> 推荐先看：`docs/QUICK_START.md`
>
> 如果你只想用一条命令完成部署、检查与 smoke 验收，直接执行：
> ```bash
> npm run ops:run:mini
> ```
> Windows：
> ```powershell
> npm run ops:run:mini
> ```

### 最常用命令

```bash
# 最小模式：前端 + 后端 + PostgreSQL + Redis
npm run ops:run:mini

# 完整模式：含 Kafka / MinIO 等依赖
npm run ops:run:full

# 只做健康检查
npm run ops:check

# 只做 smoke 验收
npm run ops:smoke

# 清理环境（保留卷）
npm run ops:cleanup
```

### 前端页面验收

如果你需要验证 Statistics 页面在“项目 / 区域接口返回空数组”时的空态提示与筛选禁用态，可执行前端验收命令：

```bash
cd frontend
npm run verify:statistics-empty-hints
```

预期输出示例：

```text
{'project_hint_visible': True, 'org_hint_visible': True, 'project_select_disabled': True, 'org_select_disabled': True}
```

这表示：
- 页面已显示“暂无项目数据，当前按全部项目展示。”
- 页面已显示“暂无区域数据，当前按全区域展示。”
- 项目与区域下拉均已进入禁用态

1. **准备环境**：
   - Docker / Docker Compose
   - JDK 17+
   - Node.js（如果需要前端）
  
2. **启动基础服务**：
    ```bash
    # 最小闭环（推荐起步）
    docker compose -f docker-compose.mini.yml up -d

    # 完整环境（含 Kafka/MinIO 等）
    docker compose -f docker-compose.full.yml up -d
    ```

3. **默认访问地址（mini / full 一致）**：
   - 前端：`http://localhost:15173`
   - 后端：`http://localhost:18080`
   - 健康检查：`http://localhost:18080/actuator/health`

4. **最小联调默认账号**：
   - 推荐 smoke 账号：`superadmin / admin123`
   - 如本地旧卷已保留历史数据，默认账号口令可能与初始化 SQL 不一致，请参考：`docs/LOGIN_TROUBLESHOOTING.md`
