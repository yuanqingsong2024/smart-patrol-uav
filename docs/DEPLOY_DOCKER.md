# Docker 部署对照（镜像加载/脚本构建/compose 启动）

本文档记录 Docker 部署流程与对照步骤，便于快速启动完整环境。

## 1. 镜像加载/构建
- 后端：`backend/platform/Dockerfile`
- 前端：`frontend/Dockerfile`

## 2. 启动流程（示例）
```
docker compose up -d
```

### 2.0 一键部署脚本（推荐）
仓库已提供一键部署脚本，可直接启动前后端与依赖服务。

**Linux/macOS：**
```bash
bash scripts/deploy-all.sh
bash scripts/deploy-all.sh mini
bash scripts/deploy-all.sh full
```

**Windows PowerShell：**
```powershell
powershell -ExecutionPolicy Bypass -File scripts/deploy-all.ps1
powershell -ExecutionPolicy Bypass -File scripts/deploy-all.ps1 mini
powershell -ExecutionPolicy Bypass -File scripts/deploy-all.ps1 full
```

支持动作：
- `up`：启动并构建
- `down`：停止环境
- `restart`：重启环境
- `ps`：查看容器状态
- `logs`：查看最近日志

示例：
```bash
bash scripts/deploy-all.sh full ps
bash scripts/deploy-all.sh mini logs
```

### 2.0.1 部署后健康检查
部署完成后，建议直接执行健康检查脚本：

**Linux/macOS：**
```bash
bash scripts/check-deploy.sh
bash scripts/check-deploy.sh mini
bash scripts/check-deploy.sh full
```

**Windows PowerShell：**
```powershell
powershell -ExecutionPolicy Bypass -File scripts/check-deploy.ps1
powershell -ExecutionPolicy Bypass -File scripts/check-deploy.ps1 mini
powershell -ExecutionPolicy Bypass -File scripts/check-deploy.ps1 full
```

脚本会检查：
- compose 容器状态
- 前端首页可访问性（`http://localhost:5173`）
- 后端健康接口（`http://localhost:8080/actuator/health`）
- `default/full` 模式下的 MinIO 控制台（`http://localhost:9001`）

### 2.0.2 一键 Smoke 验收
若希望在部署完成后直接执行一轮最小验收，可使用：

**Linux/macOS：**
```bash
bash scripts/smoke-all.sh
bash scripts/smoke-all.sh mini
bash scripts/smoke-all.sh full
```

**Windows PowerShell：**
```powershell
powershell -ExecutionPolicy Bypass -File scripts/smoke-all.ps1
powershell -ExecutionPolicy Bypass -File scripts/smoke-all.ps1 mini
powershell -ExecutionPolicy Bypass -File scripts/smoke-all.ps1 full
```

脚本默认串联：
- 健康检查（`check-deploy`）
- 主链路联调（`api-smoke`）
- Cloud 状态检查（`cloud-status-smoke`）
- 媒体闭环联调（已配置 `MEDIA_CALLBACK_SECRET` 时执行）

### 2.0.3 一键清理环境
若需要停止并清理当前环境，可使用：

**Linux/macOS：**
```bash
bash scripts/cleanup-all.sh
bash scripts/cleanup-all.sh mini
bash scripts/cleanup-all.sh full purge
```

**Windows PowerShell：**
```powershell
powershell -ExecutionPolicy Bypass -File scripts/cleanup-all.ps1
powershell -ExecutionPolicy Bypass -File scripts/cleanup-all.ps1 mini
powershell -ExecutionPolicy Bypass -File scripts/cleanup-all.ps1 full purge
```

说明：
- 默认只执行 `docker compose down --remove-orphans`，**保留卷数据**
- 显式传入 `purge` 时，会追加 `--volumes`，删除对应环境卷数据

### 2.0.4 单命令全流程入口（推荐）
如果你希望通过一个命令完成“部署 → 检查 → smoke 验收”，可直接使用总控脚本：

**Linux/macOS：**
```bash
bash scripts/run-all.sh
bash scripts/run-all.sh mini
bash scripts/run-all.sh full
```

**Windows PowerShell：**
```powershell
powershell -ExecutionPolicy Bypass -File scripts/run-all.ps1
powershell -ExecutionPolicy Bypass -File scripts/run-all.ps1 mini
powershell -ExecutionPolicy Bypass -File scripts/run-all.ps1 full
```

支持动作：
- `all`：部署 + 健康检查 + smoke 验收（默认）
- `deploy-only`：只部署
- `check-only`：只检查
- `smoke-only`：只跑 smoke
- `cleanup`：清理环境（可追加 `purge` 删除卷）

示例：
```bash
bash scripts/run-all.sh full deploy-only
bash scripts/run-all.sh default cleanup purge
```

### 2.1 启动前说明
- 默认 compose 已为后端注入媒体预览与回调签名密钥，无需额外手工补 `MEDIA_PREVIEW_SECRET`。
- `docker-compose.mini.yml` 与 `docker-compose.full.yml` 都会加载 `docker/init/02-auth-schema.sql`，初始化管理员与演示账号。
- 初始化账号口令已改为安全哈希存储，若需要重置口令，请通过数据库更新哈希值或补充后台改密流程。

### 2.1.1 本地联调关键说明

本轮本地联调配置已经做了几项关键收口，建议按下面的认知使用：

1. **前端访问地址**
   - 浏览器入口仍是：`http://localhost:15173`
   - 登录页实际路由为：`http://localhost:15173/#/login`
   - 前端已切换为 `hash` 路由模式，因此刷新登录页或其他页面时，不应再因为服务端缺少 SPA fallback 而返回 404。

2. **前端容器内已代理后端接口**
   - 前端容器内的 Nginx 已将 `/api/*` 代理到 `backend:8080`
   - WebSocket `/ws/*` 也已代理到 `backend:8080`
   - 这意味着在 compose 网络内访问前端时，不需要额外再配一层网关就能完成基础联调。

3. **启动顺序已按健康状态等待**
   - `postgres` healthy → `backend` 启动
   - `redis` healthy → `backend` 启动
   - `backend` healthy → `frontend` 启动
   - 因此如果前端迟迟未起来，优先检查前置服务是否已进入 `healthy`。

4. **推荐观察命令**
   ```bash
   docker compose -f docker-compose.mini.yml ps
   docker compose -f docker-compose.mini.yml logs -f backend
   docker compose -f docker-compose.mini.yml logs -f frontend
   ```

   重点关注：
   - `postgres` / `redis` 是否为 `healthy`
   - `backend` 是否为 `healthy`
   - `frontend` 是否为 `healthy`

5. **默认登录账号**
   - `superadmin / admin123`
   - `admin / admin123`
   - `demo / demo123`

   如果默认账号无法登录，请优先查看：`docs/LOGIN_TROUBLESHOOTING.md`

6. **旧数据卷问题**
   - `docker/init/*.sql` 只会在 PostgreSQL 数据目录首次初始化时执行
   - `02-auth-schema.sql` 中账号初始化使用了 `ON CONFLICT (username) DO NOTHING`
   - 如果你本地已有旧卷，重新 `up` 不会覆盖旧密码，`superadmin / admin123` 或 `admin / admin123` 都可能不会生效

7. **登录失败提示说明**
   - 当前前端会优先展示后端返回的真实错误
   - 普通密码错误：显示“用户名或密码不正确”
   - 登录失败次数过多：显示“登录失败次数过多，请稍后再试”

8. **镜像构建说明**
   - 前端 compose 构建上下文已收窄为 `./frontend`
   - 已增加 `frontend/.dockerignore`
   - 前端镜像使用自定义 `frontend/nginx.conf`
   - 如果再次遇到 Docker Hub 拉取 `nginx:1.27-alpine` 或 `node:22-alpine` 失败，优先判断为网络/镜像仓库问题，而不是项目代码问题

### 2.2 关键配置清单（必须项）
以下配置为后端核心功能所需，compose 中已提供默认值；如需外部化部署请显式配置。

| 配置项 | 用途 | 默认/示例 |
| --- | --- | --- |
| `DB_HOST` | 数据库主机 | `postgres` |
| `DB_PORT` | 数据库端口 | `5432` |
| `DB_NAME` | 数据库名 | `smart_patrol` |
| `DB_USER` | 数据库用户 | `postgres` |
| `DB_PASSWORD` | 数据库密码 | `postgres` |
| `REDIS_HOST` | Redis 主机 | `redis` |
| `REDIS_PORT` | Redis 端口 | `6379` |
| `KAFKA_BOOTSTRAP_SERVERS` | Kafka 地址 | `kafka:9092` |
| `MEDIA_PREVIEW_SECRET` | 资源预览签名密钥 | `smart-patrol-preview-secret` |
| `MEDIA_CALLBACK_SECRET` | 资源回调签名密钥 | `smart-patrol-callback-secret` |
| `PORT` | 后端服务端口 | `8080` |

## 3. 验收要点
- Postgres/Redis/Kafka/MinIO 正常运行
- Backend/Frontend 可访问
- 基础接口可用

### 3.1 最小闭环验证
1. 调用 `POST /api/auth/login` 确认登录成功并获得 token。
2. 调用 `POST /api/plans` 创建计划，再调用 `POST /api/plans/{id}/submit` 提交计划。
3. 通过计划相关接口生成或获取任务，再调用 `POST /api/tasks/{id}/start` 启动任务。
4. 打开总览页或任务监控页，确认 `/ws/tasks?token=...` 握手成功，并能收到状态或告警推送。
