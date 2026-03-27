# 后端配置项清单与环境化

本文档列出后端常用配置项与建议环境变量，便于部署时统一管理。

## 1. 数据库
- `DB_HOST` / `DB_PORT` / `DB_NAME`
- `DB_USER` / `DB_PASSWORD`

## 2. Redis
- `REDIS_HOST` / `REDIS_PORT`

## 3. Kafka
- `KAFKA_BOOTSTRAP_SERVERS`

## 4. MQTT / 媒体上传
- `MQTT_FILEUPLOAD_BUCKET`
- `MQTT_FILEUPLOAD_ENDPOINT`
- `MQTT_FILEUPLOAD_PROVIDER`
- `MQTT_FILEUPLOAD_ACCESS_KEY_ID`
- `MQTT_FILEUPLOAD_ACCESS_KEY_SECRET`
- `MQTT_FILEUPLOAD_SESSION_TOKEN`

## 5. Cloud Adapter（DJI）
- `DJI_APP_ID` / `DJI_APP_KEY` / `DJI_APP_SECRET` / `DJI_APP_LICENSE`
- `DJI_CLOUD_BASE_URL`
- `DJI_MQTT_BROKER_URL` / `DJI_MQTT_CLIENT_ID` / `DJI_MQTT_USERNAME` / `DJI_MQTT_PASSWORD`

## 6. 其他
- `PORT`：服务端口

## 7. 媒体存储（当前为本地存储）
- `media.storage.root`：媒体文件存储根目录（默认 `storage/media`）
- `media.storage.bucket`：逻辑桶名（默认 `media`）
- `media.upload.base-url`：上传地址前缀（默认 `/api/media/upload`）
- `media.preview.base-url`：预览地址前缀（默认 `/api/media/preview`）
- `media.preview.secret`：预览签名密钥（必须配置）
- `media.callback.secret`：上传回调签名密钥（可选）
