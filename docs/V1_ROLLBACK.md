# smart-patrol-uav 1.0 回滚说明（建议稿）

## 1. 适用范围

本文档用于说明 `1.0.0` 当前候选版 / 冻结版在发布、联调或灰度过程中，如出现问题应如何回退。  
适用前提是：当前版本仍以 Docker Compose 方式部署为主，且未完成真实 DJI Cloud / MQTT / Dock 的最终环境验收。

本文档的目标不是鼓励频繁回滚，而是确保团队在推进版本冻结、联调或内部试运行时，具备可执行、可沟通的回退路径。

---

## 2. 回滚前提

执行回滚前，应先确认以下信息：

1. 当前环境模式：`default` / `mini` / `full`
2. 当前运行版本对应的镜像、代码分支或提交号
3. 当前 `.env` / `.env.dji` 是否有临时修改
4. 当前数据库与卷数据是否允许保留
5. 当前问题属于：
   - 应用代码问题
   - 配置问题
   - 环境问题
   - 外部依赖问题（如 DJI / Broker / 设备）

回滚前建议先保留以下信息：

- `docker compose ps`
- `docker compose logs --tail=200`
- 当前使用的环境变量文件
- 如涉及数据库问题，先做数据库备份

---

## 3. 推荐回滚分级

### 3.1 一级回滚：仅重启当前环境

适用场景：

- 临时网络问题
- 容器偶发异常
- 配置已正确，但服务启动状态异常

执行方式：

```bash
bash scripts/deploy-all.sh mini restart
```

或：

```powershell
powershell -ExecutionPolicy Bypass -File scripts/deploy-all.ps1 mini restart
```

说明：

- 不切换代码版本；
- 不删除卷数据；
- 适合作为最小恢复动作。

### 3.2 二级回滚：切回上一稳定代码版本并重启

适用场景：

- 当前候选版代码导致应用功能回退；
- 主流程 smoke 或关键接口异常；
- 需要快速恢复到上一已知稳定版本。

执行思路：

1. 切回上一稳定分支 / tag / commit
2. 重新构建并启动 compose

典型方式：

```bash
git checkout <last-known-good-tag-or-commit>
bash scripts/deploy-all.sh mini up
```

或：

```powershell
git checkout <last-known-good-tag-or-commit>
powershell -ExecutionPolicy Bypass -File scripts/deploy-all.ps1 mini up
```

说明：

- 此方式适用于“代码版本导致问题”；
- 若当前镜像是本地构建，重新 `up` 会触发重建。

### 3.3 三级回滚：配置回退

适用场景：

- `.env` / `.env.dji` 错配；
- `DJI_*` 配置引入异常；
- 端口、回调密钥、Broker 参数变更导致服务异常。

执行思路：

1. 恢复上一个已知可用的配置文件；
2. 重新加载环境变量；
3. 重启 compose。

典型方式：

```bash
cp .env.dji.backup .env.dji
source scripts/load-dji-env.sh
bash scripts/deploy-all.sh mini restart
```

或：

```powershell
Copy-Item .env.dji.backup .env.dji -Force
. .\scripts\load-dji-env.ps1
powershell -ExecutionPolicy Bypass -File scripts/deploy-all.ps1 mini restart
```

说明：

- 当前 1.0 的真实 DJI 问题更可能来自配置和环境，而不是代码本身；
- 因此对 `DJI_*` 的回退优先级应高于盲目回退代码。

### 3.4 四级回滚：清理并重建环境

适用场景：

- 容器状态混乱；
- 本地依赖服务数据已污染；
- 初始化数据与当前环境强烈不一致；
- 需要完全重建联调环境。

保留卷数据清理：

```bash
bash scripts/cleanup-all.sh mini
bash scripts/deploy-all.sh mini up
```

删除卷数据并重建：

```bash
bash scripts/cleanup-all.sh mini purge
bash scripts/deploy-all.sh mini up
```

PowerShell：

```powershell
powershell -ExecutionPolicy Bypass -File scripts/cleanup-all.ps1 mini
powershell -ExecutionPolicy Bypass -File scripts/deploy-all.ps1 mini up
```

说明：

- `purge` 会删除卷数据；
- 这一步应视为高风险动作，执行前必须确认是否允许丢失当前数据库与对象存储数据。

---

## 4. 数据库与数据风险说明

当前 1.0 收口阶段，尚未单独引入新的正式数据库迁移版本作为发布必带变更项。  
因此大多数回滚场景主要是：

- 代码版本回退；
- 配置回退；
- compose 环境重建。

但仍需注意以下风险：

1. 如果执行 `cleanup-all ... purge`，会删除当前卷数据；
2. PostgreSQL 初始化 SQL 不会在已有数据卷上自动重放；
3. 若环境中已经有人工改数或新增测试数据，清卷回滚会导致这些数据丢失；
4. 若后续定版前新增数据库迁移脚本，应同步补充结构回滚策略与数据备份要求。

建议：

- 在任何高风险回滚前，先备份 PostgreSQL；
- 若只是配置问题，不要优先选择清卷重建；
- 若只是 DJI 真实联调失败，不要把外部环境问题误判为数据库问题。

---

## 5. 真实 DJI 联调场景的特殊回滚策略

针对 `DJI Cloud / MQTT / Dock` 真实联调，建议额外遵循以下原则：

### 5.1 先回退配置，再回退代码

如果问题表现为：

- `/api/cloud/status` 字段异常
- `mqttConnected=false`
- `lastInboundTopic` 长期为空
- live smoke 断言失败

优先检查：

- `.env.dji`
- `DJI_MQTT_DEFAULT_TOPICS`
- `DJI_HTTP_BASE_URL`
- `DJI_MQTT_*`

而不是第一时间回退代码版本。

### 5.2 外部环境问题不视为版本回滚条件

如果问题来自：

- 真实 Broker 不可达
- 真实设备未上线
- 凭证未开通
- 外部回调不可达

则应记录为“外部环境阻塞”，而不是触发代码回滚。

### 5.3 回滚后必须重新执行最小验证

无论回退的是代码还是配置，回退完成后至少要重新执行：

- `check-deploy`
- `api-smoke`
- 如涉及 DJI 配置，则重新执行 `cloud-status-smoke` 或 `dji-p0-live-smoke`

只有验证通过，才能认为回滚成功。

---

## 6. 当前候选版 / 冻结版建议口径

如果当前需要把 `1.0.0` 作为内部候选版或冻结版推进，建议统一使用如下口径：

> 当前版本可以作为 **1.0.0 候选版 / 冻结版** 使用，前提是明确它并非“真实 DJI / AI 完整交付版”。若后续真实环境验收失败，可优先通过配置回退或切回上一稳定代码版本恢复，不建议把外部联调阻塞误判成代码全面不可用。

---

## 7. 回滚后最小验证清单

回滚后建议至少执行以下检查：

1. `docker compose ps` 或 `deploy-all ps`
2. `GET /actuator/health`
3. `api-smoke`
4. `task-command-e2e-smoke`
5. `task-monitoring-e2e-smoke`
6. 如启用 DJI 配置：`cloud-status-smoke` / `dji-p0-live-smoke`

如果以上最小验证不能通过，则回滚不应视为完成。

---

## 8. 一句话总结

当前 `1.0.0` 的回滚重点不在复杂数据库回退，而在**代码版本切换、Docker Compose 重建、DJI 配置回退与最小验证复跑**。对于当前候选版，最稳妥的策略是：**先排查外部环境与配置，再决定是否回退代码；只有在明确代码导致回退时，才切换到上一稳定版本。**
