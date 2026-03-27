# 1.0.0-rc 排除清单

## 1. 说明

本文档用于明确：**当前仍留在本地工作区、但未纳入 `release/1.0.0-rc` 候选版冻结点的内容**。  
目标不是评价这些改动好坏，而是避免后续继续开发或再次提交时，把无关内容误混入 `1.0.0` 候选版范围。

冻结基线对应：

- 分支：`release/1.0.0-rc`
- 基线提交：`50a9d2b`

---

## 2. 排除原则

以下任一情况，默认不属于 `1.0.0-rc` 范围：

1. 与本轮 1.0 收口无直接关系的大范围功能扩展
2. 尚未完成范围确认的页面或模块
3. 通用文档全集或资料沉淀类内容
4. 本地调试产物、截图、临时文件
5. 与候选版已验证闭环无直接关系的独立增量需求

---

## 3. 当前明确排除的改动类型

### 3.1 大范围后端业务扩展模块

以下模块当前未纳入 `1.0.0-rc` 冻结点：

- `backend/platform/src/main/java/com/smartpatrol/algorithm/**`
- `backend/platform/src/main/java/com/smartpatrol/audit/**`
- `backend/platform/src/main/java/com/smartpatrol/auth/**`
- `backend/platform/src/main/java/com/smartpatrol/customer/**`
- `backend/platform/src/main/java/com/smartpatrol/dashboard/**`
- `backend/platform/src/main/java/com/smartpatrol/drc/**`
- `backend/platform/src/main/java/com/smartpatrol/live/**`
- `backend/platform/src/main/java/com/smartpatrol/plan/**`
- `backend/platform/src/main/java/com/smartpatrol/profile/**`
- `backend/platform/src/main/java/com/smartpatrol/route/**`

以及以下仍在演进中的横向扩展：

- `fleet` 下除 Dock 相关外的大量设备、供应商、维护、组织绑定扩展
- `report` 下独立 DTO / properties / domain / infrastructure 扩展
- `shared/auth/**` 认证能力补充

这些内容可能是后续版本的重要组成部分，但当前没有被纳入 `1.0.0-rc` 的冻结边界。

### 3.2 未纳入候选版的前端大范围页面与结构改造

以下前端改动当前不属于 `1.0.0-rc`：

- `frontend/src/views/AlgorithmManagement/**`
- `frontend/src/views/CustomerManagement/**`
- `frontend/src/views/DeviceManagement/**`
- `frontend/src/views/PersonnelManagement/**`
- `frontend/src/views/ProfileCenter/**`
- `frontend/src/views/RouteManagement/**`
- `frontend/src/views/SystemManagement/**`
- `frontend/src/views/TaskManagement/**`
- `frontend/src/views/Reports.vue`
- `frontend/src/views/Statistics.vue`
- `frontend/src/views/Forbidden.vue`
- `frontend/src/views/NotFound.vue`

以及相关配套目录：

- `frontend/src/components/**`
- `frontend/src/layouts/**`
- `frontend/src/stores/**`
- `frontend/src/types/**`
- `frontend/src/assets/**`
- `frontend/scripts/**`

说明：

- 这些内容体量大、变更面广；
- 当前候选版冻结重点在后端闭环、脚本验收与发布材料；
- 若后续需要纳入，应以独立范围再次评估。

### 3.3 通用资料沉淀与大批文档新增

以下文档集合当前不属于 `1.0.0-rc` 必带范围：

- `docs/ARCHITECTURE*.md`
- `docs/BACKEND_*.md`
- `docs/DB_SCHEMA*.sql`
- `docs/DEVICE_*`
- `docs/FEATURE_*`
- `docs/REPORT_*`
- `docs/SYSTEM_*`
- `docs/DJI_CLOUD_API_*`
- `docs/cn/**`

这些文档大多属于：

- 资料沉淀
- 接口背景说明
- 规划或专题设计
- 外部平台对接资料整理

它们对团队长期有价值，但当前不应与 `1.0.0-rc` 候选版冻结基线混为一体。

### 3.4 未纳入候选版的通用脚本集合

当前仍未纳入 `1.0.0-rc` 的脚本包括但不限于：

- `scripts/api-smoke.*`
- `scripts/backend-test.*`
- `scripts/check-deploy.*`
- `scripts/cleanup-all.*`
- `scripts/command-ack-smoke.*`
- `scripts/deploy-all.*`
- `scripts/dock-sync-smoke.*`
- `scripts/media-smoke.*`
- `scripts/mqtt-smoke.*`
- `scripts/run-all.*`
- `scripts/ws-auth-smoke.ps1`
- `scripts/ws-auth-smoke.sh`
- `scripts/ws-reconnect-smoke.ps1`
- `scripts/ws-reconnect-smoke.sh`

说明：

- 这不代表这些脚本没价值；
- 只是当前冻结点已用更聚焦的候选版脚本组合满足离线验收目的；
- 若后续要做“完整联调工具集”提交，应独立成组处理。

---

## 4. 当前剩余的已跟踪修改文件

以下已跟踪但未纳入 `1.0.0-rc` 的修改，应视为**高风险混入项**：

- `README.md`
- `backend/platform/pom.xml`
- `backend/platform/src/main/java/com/smartpatrol/SmartPatrolApplication.java`
- `backend/platform/src/main/java/com/smartpatrol/alert/api/AlertController.java`
- `backend/platform/src/main/java/com/smartpatrol/alert/application/AlertService.java`
- `backend/platform/src/main/java/com/smartpatrol/fleet/application/FleetService.java`
- `backend/platform/src/main/java/com/smartpatrol/fleet/domain/Device.java`
- `backend/platform/src/main/java/com/smartpatrol/fleet/domain/DeviceStatus.java`
- `backend/platform/src/main/java/com/smartpatrol/fleet/infrastructure/DeviceRepository.java`
- `backend/platform/src/main/java/com/smartpatrol/media/api/MediaController.java`
- `backend/platform/src/main/java/com/smartpatrol/report/api/ReportController.java`
- `backend/platform/src/main/java/com/smartpatrol/report/application/ReportService.java`
- `backend/platform/src/test/java/com/smartpatrol/SmartPatrolApplicationTests.java`
- `backend/pom.xml`
- `docker/init/01-mvp-schema.sql`
- `docs/DEVELOPMENT.md`
- `frontend/package.json`
- `frontend/src/main.ts`
- `frontend/src/router/index.ts`
- `frontend/src/styles/main.css`
- `frontend/src/views/MediaLibrary/MediaLayout.vue`

这些文件一旦后续误提交，很可能把候选版边界重新打散。

---

## 5. 明显风险项

以下内容默认不应进入任何正式候选版提交：

- `statistics-debug.png`
- 任意本地截图、调试图片、临时产物
- 真实 `.env.dji` 或其他真实凭证文件
- 未经范围确认的 `.github/**`、`.gitignore`、Dockerfile 等仓库级文件

如果后续确实需要纳入，必须先单独说明原因并重新评估影响面。

---

## 6. 后续操作建议

为避免误混候选版范围，建议遵循以下原则：

1. 后续若继续在 `develop` 上开发，默认以 `release/1.0.0-rc` 为冻结基线；
2. 任何补充到 `1.0.0-rc` 的改动，都应能明确回答“它是否直接影响 1.0 候选版验收结果”；
3. 再次提交前，先对照本文档检查是否引入了被排除的模块、页面或文档集合；
4. 若某块排除内容需要正式纳入，应单独形成一轮范围确认，而不是顺手混入。

---

## 7. 一句话结论

`release/1.0.0-rc` 已经固定了当前候选版基线；而本地剩余大量未提交内容，默认都应视为**不属于 1.0.0 候选版**，除非后续经过单独确认再纳入。
