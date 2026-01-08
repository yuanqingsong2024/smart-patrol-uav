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

1. **准备环境**：
   - Docker / Docker Compose
   - JDK 17+
   - Node.js（如果需要前端）
  
2. **启动基础服务**：
   ```bash
   docker compose up -d postgres redis minio mq media
