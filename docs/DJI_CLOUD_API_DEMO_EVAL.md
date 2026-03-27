# DJI Cloud API Demo 技术栈对齐评估

本文档用于对齐 DJI 官方 Demo 技术栈与当前项目选型，识别差异与风险点。

## 1. 官方 Demo 典型选型（示例）
> 具体版本以官方文档为准
- Java / Spring Boot
- MQTT Broker（如 EMQX）
- MySQL
- Redis
- Nginx

## 2. 当前项目选型
- Spring Boot 3
- PostgreSQL（可选 TimescaleDB）
- Redis
- Kafka / RocketMQ
- MinIO

## 3. 差异与影响
- **数据库**：官方 Demo 多为 MySQL，当前为 PostgreSQL，需要适配 SQL 与数据类型
- **MQTT**：需验证 Broker 兼容性与 QoS 行为
- **依赖版本**：校验 SDK/协议版本与 Demo 的一致性

## 4. 对齐建议
- 以 Demo 为基准校验 API 字段与协议
- 对关键能力进行冒烟测试（任务/遥测/告警/媒体）
- 记录差异并制定兼容策略
