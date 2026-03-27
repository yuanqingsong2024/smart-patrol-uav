# 2) **项目简写名称与文件夹名称**

- **简写名称**: `smart-patrol-uav`
- **文件夹名称**: `smart-patrol-low-altitude-platform`

---

## Docker Compose 启动

```bash
# 最小闭环（推荐起步）
docker compose -f docker-compose.mini.yml up -d

# 完整环境（含 Kafka/MinIO 等）
docker compose -f docker-compose.full.yml up -d
```

```

另见功能细化设计文档：`docs/FEATURE_DESIGN.md`
另见功能开发任务清单：`docs/FEATURE_TASKS.md`
另见里程碑与排期：`docs/FEATURE_MILESTONES.md`
另见每周任务拆分：`docs/FEATURE_WEEKLY_TASKS.md`
另见测试用例清单：`docs/FEATURE_TESTS.md`
另见模块检查清单：`docs/FEATURE_CHECKLIST.md`
另见计划管理详细拆解：`docs/PLAN_DETAIL.md`
另见任务管理详细拆解：`docs/TASK_DETAIL.md`
另见接口示例与字段字典：`docs/API_EXAMPLES.md`
另见接口响应详细示例：`docs/API_RESPONSES_DETAIL.md`
另见性能压测与容量预估：`docs/PERF_CAPACITY.md`
另见设备管理详细拆解：`docs/DEVICE_DETAIL.md`
另见资源/媒体库详细拆解：`docs/MEDIA_DETAIL.md`
另见任务监控详细拆解：`docs/MONITOR_DETAIL.md`
另见系统管理详细拆解：`docs/SYSTEM_DETAIL.md`
另见客户管理详细拆解：`docs/CUSTOMER_DETAIL.md`
另见人员设备详细拆解：`docs/PERSONNEL_DETAIL.md`
另见算法管理详细拆解：`docs/ALGORITHM_DETAIL.md`
另见航线预演详细拆解：`docs/ROUTE_SIM_DETAIL.md`
另见个人中心详细拆解：`docs/PROFILE_DETAIL.md`
另见数据库表设计：`docs/DB_SCHEMA.md`
另见数据存储规划说明：`docs/DATA_STORAGE.md`
另见数据保留与容量规划：`docs/DATA_RETENTION.md`
另见 TimescaleDB 策略脚本：`docs/TIMESCALE_POLICY.sql`
另见缓存与指标策略细化：`docs/CACHE_METRICS.md`
另见备份与灾备策略：`docs/BACKUP_DR.md`
另见错误码与异常规范：`docs/ERROR_CODES.md`
另见错误码提示映射：`docs/ERROR_MAPPING.md`
另见错误码返回示例：`docs/ERROR_EXAMPLES.md`
另见权限矩阵：`docs/PERMISSIONS.md`
另见监控与告警策略：`docs/OBSERVABILITY.md`
另见数据库索引/分区策略：`docs/DB_INDEX_PARTITION.md`
另见前后端实现子任务清单：`docs/IMPLEMENTATION_TASKS.md`
另见 TimescaleDB 参数优化建议：`docs/TIMESCALE_TUNING.md`
另见整体技术架构文档：`docs/ARCHITECTURE.md`
另见 Sa-Token 集成说明：`docs/SA_TOKEN.md`

# 3) **功能设计与架构文档（给 Codex 参考）**

```markdown
# 智巡低空巡查平台（Smart Patrol Low-Altitude Platform）功能设计与架构文档

## 1. 项目目标
该项目目标是构建一个智能无人机巡查平台，集成大疆 DJI Dock 设备，提供任务调度、设备状态监控、遥测数据展示、智能告警、工单闭环等功能。

## 2. 关键模块

### 2.1 设备管理模块（Fleet）
- **功能**：设备接入、注册、状态展示（在线/离线、电量、健康状态）
- **与架构关联**：
  - 使用 **Cloud API** 接入 DJI Dock 设备
  - 使用 **MQTT** 协议实时接收设备状态数据
  - **设备管理（Fleet）** 模块：显示设备的状态、任务进度、设备配置
- **输入输出**：设备注册请求、设备状态更新事件

### 2.2 任务管理模块（Mission）
- **功能**：任务创建、航线管理、任务调度、任务执行状态回传
- **与架构关联**：
  - **任务管理（Mission）** 模块：维护任务的生命周期、执行状态
  - 使用 **Cloud Adapter** 下发任务指令至设备
  - 任务执行状态通过设备回传并更新任务状态
- **输入输出**：任务创建请求、任务状态回传事件、设备执行数据

### 2.3 遥测与态势模块（Telemetry）
- **功能**：实时遥测数据（位置、高度、电量等），任务轨迹回放
- **与架构关联**：
  - **Telemetry** 模块：实时接收并展示设备的遥测数据
  - 轨迹数据存储可以使用 **PostgreSQL/TimescaleDB**
- **输入输出**：遥测数据流（位置、电量等），轨迹查询请求

### 2.4 智能分析与告警模块（AI + Alert）
- **功能**：基于 AI 推理的异常检测（如设备故障、区域入侵等），告警推送与处置
- **与架构关联**：
  - **AI 服务**：处理视频流的目标检测、异常识别（基于 TensorFlow / ONNX）
  - **告警管理（Alert）** 模块：生成告警并推送至前端，支持人工确认与处理
- **输入输出**：AI 推理任务请求、告警推送事件、告警确认操作

### 2.5 媒体管理模块（Media）
- **功能**：视频流转发、录制、回放索引与归档
- **与架构关联**：
  - **SRS/ZLMediaKit** 作为视频流转发与存储服务，使用 **MinIO** 存储录制文件
  - 平台通过 **Cloud Adapter** 获取媒体流地址并进行索引
- **输入输出**：视频流接入请求、录制文件索引

### 2.6 报表与统计模块（Report）
- **功能**：任务完成率、设备使用情况、告警统计等数据可视化与报表生成
- **与架构关联**：
  - **Report** 模块：聚合数据、生成报表
  - 数据统计基于设备、任务、告警等信息
- **输入输出**：报表生成请求，数据统计结果

## 3. 架构设计

### 3.1 架构层次
- **前端层（Vue3 + Uniapp）**：展示任务、设备、告警等实时数据，支持 WebSocket / SSE 实时更新
- **平台核心层（Spring Boot）**：
  - 模块化单体架构：设备管理（Fleet）、任务管理（Mission）、遥测（Telemetry）、告警（Alert）等
  - 可扩展微服务架构：后续可拆分为任务调度服务、设备管理服务、AI 推理服务等
- **Cloud Adapter 层（DJI Cloud API 接入）**：
  - 设备状态、任务下发与回传
  - 数据推送与接收

### 3.2 技术栈
- **Backend**: Spring Boot 3, Kafka / RocketMQ, PostgreSQL / TimescaleDB, Redis
- **AI**: Python (FastAPI + TensorFlow / ONNX)
- **Cloud API**: DJI Cloud API (MQTT / HTTP)
- **Messaging**: Kafka / RocketMQ
- **Object Storage**: MinIO

### 3.3 数据流与事件驱动
- **事件驱动**：MQTT 消息、WebSocket / SSE 实时推送
- **数据流**：设备状态数据、任务状态、遥测数据、AI 推理结果、告警推送等

---

## 4. 开发提示词文档（给 Codex）

### 4.1 开发方向与任务拆解

- **设备管理模块**：开发设备注册、状态更新、设备健康管理功能，接入 DJI Cloud API，处理设备生命周期管理（注册、心跳、故障监控）。
  
- **任务管理模块**：实现任务创建、调度、执行状态回传、任务生命周期管理。任务状态回传通过 Cloud Adapter 与设备端交互。

- **遥测与态势模块**：集成设备的遥测数据（位置、电量、状态等），实时接收并展示。提供任务轨迹回放功能。

- **智能分析与告警模块**：开发 AI 服务用于视频流的实时目标检测与异常分析。基于检测结果生成告警并推送到前端。提供人工确认与闭环功能。

- **媒体管理模块**：实现视频流转发、录制、回放索引与存储。视频流通过 SRS/ZLMediaKit 转发，录制文件存储在 MinIO。

- **报表与统计模块**：实现任务完成率、设备使用情况、告警统计等功能，生成数据报表并可视化。

---
