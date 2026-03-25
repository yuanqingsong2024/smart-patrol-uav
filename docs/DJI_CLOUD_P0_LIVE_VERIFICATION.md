# DJI Cloud / MQTT / Dock P0 真实联调验收说明

本文档用于执行 `docs/V1_RELEASE_TASKS.md` 中 DJI Cloud / MQTT / Dock 三项 P0 的真实环境验收。  
目标不是替代代码测试，而是把“代码已具备能力”推进到“真实环境已验证并可勾选”。

除分步执行外，也可以直接使用 `scripts/dji-p0-live-smoke.sh` 一次性输出 Cloud 状态、最近 MQTT 事件、Dock 列表三段留证。

---

## 1. 适用范围

本说明覆盖以下三项 P0：

1. DJI Cloud 真实接入完成
2. MQTT 真实链路完成
3. Dock 状态真实同步完成

仅当本文档中的真实环境验证留痕完成后，才允许在 `docs/V1_RELEASE_TASKS.md` 中将对应条目标记为 `[x]`。

---

## 2. 前置条件

执行前必须确认以下条件已经满足：

- 后端服务已启动并可访问 `http://<host>:18080/api`
- 已具备有效登录账号
- 已配置真实 DJI Cloud 凭证：
  - `DJI_APP_ID`
  - `DJI_APP_KEY`
  - `DJI_APP_SECRET`
  - `DJI_APP_LICENSE`
- 已配置真实 DJI MQTT 连接参数：
  - `DJI_MQTT_ENABLED=true`
  - `DJI_MQTT_BROKER_URL`
  - `DJI_MQTT_CLIENT_ID`
  - `DJI_MQTT_USERNAME`
  - `DJI_MQTT_PASSWORD`
  - `DJI_MQTT_DEFAULT_TOPICS`
- 真实 Dock / 设备已上线，且会向已配置主题推送消息
- 如需验收回调链路，外部回调地址已可被 DJI Cloud 真实访问

### 2.1 推荐启动方式（Docker Compose）

仓库当前最短真实联调路径是通过 Docker Compose 启动 backend。  
执行前先基于示例文件准备环境变量：

```bash
cp .env.dji.example .env.dji
```

然后把 `.env.dji` 中的示例值替换为真实 DJI 环境值，并通过仓库脚本导入后再启动：

建议先做一次静态预检：

```bash
bash scripts/dji-env-check.sh
```

```bash
source scripts/load-dji-env.sh
bash scripts/deploy-all.sh mini up
```

PowerShell 可使用：

```powershell
powershell -ExecutionPolicy Bypass -File scripts/dji-env-check.ps1
```

```powershell
. .\scripts\load-dji-env.ps1
powershell -ExecutionPolicy Bypass -File scripts/deploy-all.ps1 mini up
```

说明：

- Compose 已支持将 `DJI_*` 与 `DJI_MQTT_DEFAULT_TOPICS` 透传到 backend 容器
- `.env.dji` 不应提交到仓库
- 修改配置后需要重新 `up --build` 或 `restart` backend 才会生效
- 推荐顺序：`dji-env-check` → `load-dji-env` → `deploy-all` → `dji-p0-live-smoke`

如果希望直接执行 P0 组合留证，也可以在加载环境后继续执行：

```bash
source scripts/load-dji-env.sh
bash scripts/dji-p0-live-smoke.sh
```

```powershell
. .\scripts\load-dji-env.ps1
powershell -ExecutionPolicy Bypass -File scripts/dji-p0-live-smoke.ps1
```

---

## 3. 代码侧已具备的基础能力

当前仓库已具备以下代码能力：

- `/api/cloud/status` 可返回：
  - `credentialsConfigured`
  - `mqttEnabled`
  - `mqttConnected`
  - `subscribedTopicCount`
  - `lastInboundTopic`
  - `lastInboundAt`
- Cloud MQTT 入站 JSON 消息会转入 `MqttPropertyService`
- MQTT 网关状态消息会驱动 Dock 状态同步
- 未接收到真实状态前，未知 Dock 默认不会再被视为在线

因此，真实联调的关键已经不是“代码有没有入口”，而是“真实环境有没有把入口跑通”。

---

## 4. 验收步骤

如希望通过统一 smoke 入口执行，可直接使用：

### Linux / Git Bash

```bash
CLOUD_SMOKE_PROFILE=live \
BASE_URL=http://localhost:18080 \
SMOKE_USERNAME=superadmin \
SMOKE_PASSWORD=admin123 \
bash scripts/smoke-all.sh mini
```

若需要一次性导出三段 P0 留证，可执行：

```bash
BASE_URL=http://localhost:18080 \
SMOKE_USERNAME=superadmin \
SMOKE_PASSWORD=admin123 \
GATEWAY_SN=DOCK-001 \
DOCK_KEYWORD=DOCK-001 \
MIN_SUBSCRIBED_TOPICS=1 \
REQUIRE_LAST_INBOUND=true \
bash scripts/dji-p0-live-smoke.sh
```

Windows PowerShell 可执行：

```powershell
$env:BASE_URL="http://localhost:18080"
$env:SMOKE_USERNAME="superadmin"
$env:SMOKE_PASSWORD="admin123"
$env:GATEWAY_SN="DOCK-001"
$env:DOCK_KEYWORD="DOCK-001"
$env:MIN_SUBSCRIBED_TOPICS="1"
$env:REQUIRE_LAST_INBOUND="true"
powershell -ExecutionPolicy Bypass -File scripts/dji-p0-live-smoke.ps1
```

或使用 npm 统一入口：

```powershell
npm run ops:smoke:dji-p0
```

### PowerShell

```powershell
$env:CLOUD_SMOKE_PROFILE="live"
$env:BASE_URL="http://localhost:18080"
$env:SMOKE_USERNAME="superadmin"
$env:SMOKE_PASSWORD="admin123"
powershell -ExecutionPolicy Bypass -File scripts/smoke-all.ps1 mini
```

说明：

- `CLOUD_SMOKE_PROFILE=live` 时，`smoke-all` 会自动为 Cloud 状态检查注入严格断言默认值
- 若需要放宽或覆盖断言，可继续显式传入 `EXPECT_*` / `MIN_SUBSCRIBED_TOPICS` / `REQUIRE_LAST_INBOUND`

### 4.1 验收 DJI Cloud 状态面

执行 Linux / Git Bash 版本：

```bash
BASE_URL=http://localhost:18080 \
SMOKE_USERNAME=superadmin \
SMOKE_PASSWORD=admin123 \
EXPECT_MQTT_ENABLED=true \
EXPECT_HTTP_CONFIGURED=true \
EXPECT_CREDENTIALS_CONFIGURED=true \
MIN_SUBSCRIBED_TOPICS=1 \
REQUIRE_LAST_INBOUND=false \
bash scripts/cloud-status-smoke.sh
```

执行 PowerShell 版本：

```powershell
$env:BASE_URL="http://localhost:18080"
$env:SMOKE_USERNAME="superadmin"
$env:SMOKE_PASSWORD="admin123"
$env:EXPECT_MQTT_ENABLED="true"
$env:EXPECT_HTTP_CONFIGURED="true"
$env:EXPECT_CREDENTIALS_CONFIGURED="true"
$env:MIN_SUBSCRIBED_TOPICS="1"
$env:REQUIRE_LAST_INBOUND="false"
powershell -ExecutionPolicy Bypass -File scripts/cloud-status-smoke.ps1
```

通过标准：

- 脚本返回成功
- `credentialsConfigured=true`
- `mqttEnabled=true`
- `subscribedTopicCount >= 1`
- `lastError` 为空，或仅为已知非阻断信息

### 4.2 验收真实 MQTT 入站链路

让真实 Dock / 设备向 `DJI_MQTT_DEFAULT_TOPICS` 覆盖的主题主动上报一条状态消息，再执行：

```bash
BASE_URL=http://localhost:18080 \
SMOKE_USERNAME=superadmin \
SMOKE_PASSWORD=admin123 \
EXPECT_MQTT_ENABLED=true \
EXPECT_HTTP_CONFIGURED=true \
EXPECT_CREDENTIALS_CONFIGURED=true \
MIN_SUBSCRIBED_TOPICS=1 \
REQUIRE_LAST_INBOUND=true \
bash scripts/cloud-status-smoke.sh
```

通过标准：

- `mqttConnected=true`
- `lastInboundTopic` 非空
- `lastInboundAt` 非空
- `lastInboundTopic` 与真实联调主题一致或属于其预期集合

### 4.3 验收 Dock 状态真实同步

在真实设备完成一次 MQTT 状态上报后，检查后端 Dock 列表与监控页状态：

1. 访问 `/api/docks`
2. 确认对应 `dock.code` 状态由真实消息驱动更新
3. 确认未收到真实消息的未知 Dock 不会被误显示为在线

通过标准：

- 真实 Dock 状态可更新为 `ONLINE` / `OFFLINE` / 对应业务态
- 设备断链后状态可回落或体现异常
- 不再依赖手工 `/api/docks/sync` 才能看到在线态

---

## 5. 回调链路额外验收

`DJI Cloud 真实接入完成` 除 MQTT 外，还需要补完以下留痕：

- Token 获取成功截图或日志
- 设备注册成功截图或日志
- 回调验签成功留痕
- 重放请求被拒绝或被识别为重复的留痕

若这些证据不完整，则该项仍不得勾选完成。

---

## 6. 建议留证格式

建议每次真实联调至少保存以下内容：

- 执行时间
- 环境名称（dev / sit / pre）
- 使用的 Dock 编码 / 设备序列号
- `cloud-status-smoke` 输出原文
- `dji-p0-live-smoke.sh` 输出原文（若使用组合脚本）
- `/api/docks` 返回片段
- 若涉及回调：验签成功与重放拦截证据
- 结果结论：通过 / 未通过 / 阻塞

---

## 7. 与发布清单的关系

执行完本文档后：

- 若真实证据完整，可在 `docs/V1_RELEASE_TASKS.md` 对应条目改为 `[x]`
- 若仅完成代码侧准备，不能勾选，只能更新“当前进展”
- 若被真实环境阻塞，必须在发布说明中写清阻塞点，不能口头视为已完成
