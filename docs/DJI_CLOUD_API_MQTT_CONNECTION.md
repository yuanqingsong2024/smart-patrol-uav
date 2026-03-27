# DJI Cloud API MQTT 连接与重连策略

本文档定义 MQTT 连接参数、重连策略与心跳建议，作为 Cloud Adapter 接入的基础配置。

## 1. 连接参数（建议）
- `brokerUrl`：MQTT Broker 地址（SSL/非 SSL）
- `clientId`：客户端 ID（建议包含环境/租户标识）
- `username` / `password`：账号密码
- `ssl`：是否启用 SSL
- `keepAliveSeconds`：心跳周期（默认 60 秒）
- `qos`：消息质量等级（默认 1）
- `cleanSession`：是否清理会话（默认 true）

## 2. 重连策略（建议）
- 初始重连等待：2 秒
- 最大重连等待：30 秒
- 指数退避倍数：2.0
- 连接异常时自动重连，直到成功或达到上限（可选）

示例配置（环境变量）：
```
DJI_MQTT_ENABLED=true
DJI_MQTT_BROKER_URL=ssl://mqtt.example.com:8883
DJI_MQTT_CLIENT_ID=smartpatrol-dev
DJI_MQTT_USERNAME=xxx
DJI_MQTT_PASSWORD=xxx
DJI_MQTT_SSL=true
DJI_MQTT_KEEP_ALIVE_SECONDS=60
DJI_MQTT_QOS=1
DJI_MQTT_CLEAN_SESSION=true
DJI_MQTT_RECONNECT_INITIAL_SECONDS=2
DJI_MQTT_RECONNECT_MAX_SECONDS=30
DJI_MQTT_RECONNECT_MULTIPLIER=2.0
```

## 3. 验收要点
- 启动后能建立连接并保持心跳
- 断网后自动重连并恢复订阅
- QoS 设置与订阅策略一致
