# 前端配置项清单与环境化

本文档列出前端需要环境化的配置项（Vite 环境变量）。

## 1. 必要配置
- `VITE_API_BASE_URL`：后端 API 基础地址（默认 `/api`）
- `VITE_WS_BASE_URL`：WebSocket 基础地址（用于 `/ws/tasks`）

## 2. 可选配置
- `VITE_AMAP_KEY`：高德地图 Key（如启用地图）
- `VITE_RTMP_BASE_URL`：直播拉流基础地址（如启用）

## 3. 示例
```
VITE_API_BASE_URL=https://api.example.com
VITE_WS_BASE_URL=wss://api.example.com
VITE_AMAP_KEY=xxxx
VITE_RTMP_BASE_URL=https://stream.example.com
```
