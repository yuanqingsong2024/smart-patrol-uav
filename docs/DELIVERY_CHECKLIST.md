# 本轮交付清单

## 1. 交付目标

本轮主要完成以下目标：

- 修复本地 backend 容器启动失败问题
- 修复 `admin / admin123` 登录失败问题
- 修复登录页滑块验证不可用问题
- 修复登录页刷新后 404 问题
- 修复首页“总览数据加载失败”问题
- 实现首页顶部通知中心与管理员菜单交互
- 将首页核心统计与卡片数据改为真实后台数据
- 补充本地首页演示种子数据
- 优化本地 Docker 联调运行链路与排障文档

---

## 2. 本轮涉及的核心文件

### 后端
- `backend/platform/pom.xml`
- `backend/platform/src/main/java/com/smartpatrol/dashboard/api/OverviewController.java`
- `backend/platform/src/main/java/com/smartpatrol/dashboard/application/OverviewMetrics.java`
- `backend/platform/src/main/java/com/smartpatrol/dashboard/application/OverviewService.java`
- `backend/platform/src/main/java/com/smartpatrol/dashboard/application/DeviceSummaryCard.java`
- `backend/platform/src/main/java/com/smartpatrol/system/domain/SystemUser.java`

### 前端
- `frontend/src/views/Login.vue`
- `frontend/src/views/Dashboard.vue`
- `frontend/src/services/api.ts`
- `frontend/src/router/index.ts`

### 初始化与运行配置
- `docker/init/01-mvp-schema.sql`
- `docker/init/02-auth-schema.sql`
- `frontend/Dockerfile`
- `frontend/.dockerignore`
- `frontend/nginx.conf`
- `docker-compose.mini.yml`
- `docker-compose.yml`
- `docker-compose.full.yml`

### 文档
- `docs/LOGIN_TROUBLESHOOTING.md`
- `docs/DEPLOY_DOCKER.md`
- `docs/DB_SCHEMA.md`

---

## 3. 已完成功能

### 3.1 登录链路
- [x] backend 可执行 JAR 打包修复
- [x] `admin / admin123` 登录成功
- [x] 登录页滑块验证可正常解锁
- [x] 登录错误提示更准确
- [x] 登录页采用 hash 路由，刷新不再 404

### 3.2 首页总览
- [x] `/overview/metrics` 正常
- [x] `/overview/map` 正常
- [x] `/overview/trends` 正常
- [x] `/overview/alerts` 正常
- [x] `/overview/device-summary` 正常
- [x] 页面不再出现“总览数据加载失败”

### 3.3 首页顶部交互
- [x] 通知按钮可展开通知面板
- [x] 管理员区域可展开用户菜单
- [x] 支持退出登录并跳转回登录页

### 3.4 首页真实数据化
- [x] 飞手总人数改为真实后台数据
- [x] 在线飞手人数改为真实后台数据
- [x] 飞行里程改为真实后台数据
- [x] 飞行时长改为真实后台数据
- [x] 通知列表改为真实后台数据
- [x] 设备信息卡片改为真实后台摘要接口

### 3.5 首页地图
- [x] marker 不再使用固定数组摆放
- [x] marker 改为基于经纬度范围相对映射
- [x] 增加投影留白，避免贴边
- [x] 无数据/无坐标时保留平稳退化
- [x] 第三台演示设备补充坐标，点位分布更自然

### 3.6 本地演示数据
- [x] 补充机坪种子数据
- [x] 补充设备种子数据
- [x] 补充飞手种子数据
- [x] 补充计划种子数据
- [x] 补充任务种子数据
- [x] 补充飞手分配种子数据
- [x] 补充遥测种子数据
- [x] 补充设备告警种子数据
- [x] 补充 HMS 告警种子数据

### 3.7 Docker 联调
- [x] frontend Docker build context 收窄到 `./frontend`
- [x] 增加 frontend 自定义 Nginx 配置
- [x] 增加 `/api` 与 `/ws` 代理
- [x] 增加 `postgres / redis / backend / frontend` 健康检查
- [x] compose 启动顺序改为按健康状态等待
- [x] 补充本地 Docker 排障文档

---

## 4. 验证结果

### 4.1 环境验证
- [x] `docker compose -f docker-compose.mini.yml up --build` 可正常启动
- [x] `postgres` 状态正常
- [x] `redis` 状态正常
- [x] `backend` 状态正常
- [x] `frontend` 状态正常
- [x] `GET /actuator/health` 返回 `{"status":"UP"}`

### 4.2 登录验证
- [x] 打开 `http://localhost:5173/#/login`
- [x] 输入 `admin / admin123`
- [x] 完成滑块验证
- [x] 成功登录并跳转首页

### 4.3 首页验证
- [x] 首页核心指标显示非空演示数据
- [x] 设备信息卡片显示真实设备摘要
- [x] 通知面板显示真实告警内容
- [x] 地图 marker 已渲染且分布合理

---

## 5. 当前默认访问方式

- 前端登录页：`http://localhost:5173/#/login`
- 后端健康检查：`http://localhost:8080/actuator/health`

### 默认账号
- `admin / admin123`
- `demo / demo123`

---

## 6. 当前已知说明

### 6.1 地图仍为静态底图
当前首页地图底图仍是静态图片。
虽然 marker 已基于真实经纬度做相对映射，但还不是 GIS 级真实地图。

### 6.2 初始化脚本生效条件
已有 PostgreSQL 数据卷不会自动重放初始化 SQL。
如需完整重现本轮种子数据，应使用新库或清理旧卷后重新启动。

### 6.3 仓库仍有无关未提交内容
当前仓库中仍存在大量与本轮无关的未提交文件。
提交时必须按文件精确 `git add`，不要使用 `git add .`。

---

## 7. 建议提交分组

### 提交 1
- 后端启动与本地初始化结构修复

### 提交 2
- 首页总览后端真实数据接口

### 提交 3
- 前端登录流程与首页交互展示修复

### 提交 4
- 本地 Docker 联调与排障文档优化

---

## 8. 后续建议

### 如继续开发
建议优先级如下：

1. 接入真实地图组件，替换静态底图
2. 为通知中心增加已读/未读和详情能力
3. 补充首页自动化测试
4. 持续将其他页面从演示数据切换为真实后台数据

### 如当前准备收口
建议顺序：

1. 按既定 4 组提交 commit
2. 推送分支
3. 创建 PR
4. 使用中文 PR 描述提交评审
