# smart-patrol-uav 1.0 变更清单（建议稿）

## 1. 说明

本文档用于汇总 `1.0.0` 当前阶段的核心变更内容。  
重点不是列出所有零散提交，而是从交付视角说明：

- 这次 1.0 收口到底改了哪些模块；
- 哪些配置与联调方式发生了变化；
- 哪些能力已经具备、哪些仍停留在准备阶段；
- 发布、测试、联调时需要关注哪些新增要求。

本文档默认与以下文档配套阅读：

- `docs/V1_RELEASE_TASKS.md`
- `docs/V1_STATUS_REPORT.md`
- `docs/V1_RELEASE_NOTES.md`

---

## 2. 核心模块变化

### 2.1 主流程联调能力收口

本轮围绕 1.0 主链路完成了以下能力收口：

- 登录 → 设备 → 航线 → 计划 → 任务 → 监控入口 的联调链路可复现；
- 主流程 smoke 脚本已形成稳定入口；
- 主流程相关文档与当前实现口径已重新对齐。

这意味着 1.0 不再停留在“接口分散可测”，而是具备了完整的离线主流程验收路径。

### 2.2 任务控制与回执闭环增强

围绕任务控制链路，本轮补齐了非真机离线复验能力：

- 新增任务指令闭环组合脚本；
- 串联任务创建、指令下发、回执、命令审计、状态审计；
- 可直接验证暂停类指令的回执与审计一致性。

这部分变化的意义在于，1.0 已经可以在没有真机的情况下复验“指令链路是否闭环”。

### 2.3 监控联动闭环增强

围绕任务监控能力，本轮补齐了以下链路：

- 遥测写入与读取；
- 流心跳与流统计；
- 任务轨迹与回放；
- WebSocket 鉴权与重连；
- 非真机监控联动组合脚本。

对应结果是：监控页依赖的后端实时链路、轨迹链路与流状态链路，已经具备离线闭环验证能力。

### 2.4 DJI Cloud / MQTT / Dock 真实链路准备增强

围绕真实 DJI 接入，本轮并没有宣称“真实环境已完成”，而是把准备工作补齐到了可随时进场联调的程度，包括：

- Cloud 状态接口增强；
- Cloud MQTT 入站处理链路接通；
- Dock 状态同步内存态联动；
- 真实联调 smoke 脚本与 live profile；
- 环境变量模板、预检脚本、环境加载脚本。

这部分变化将阻塞点从“代码未实现”前移成了“真实环境未到位”。

### 2.5 AI / 算法能力状态明确

本轮没有将 AI 功能扩展为 1.0 的正式交付能力，但明确了其在系统中的当前状态：

- 仓库内已有 `algorithm` 模块与相关服务 / 控制器；
- 任务侧已有 AI 事件相关接口入口；
- 1.0 文档口径中，AI 不按“已落地真实服务”承诺，而按“已引入结构、后续能力待明确”处理。

这项变化属于“状态澄清”，不是“能力上线”。

---

## 3. 配置变化

### 3.1 Docker Compose 注入能力增强

本轮对运行配置的关键变化是：

- `docker-compose.yml`
- `docker-compose.mini.yml`
- `docker-compose.full.yml`

均已支持将以下环境变量透传到 backend：

- `DJI_APP_ID`
- `DJI_APP_KEY`
- `DJI_APP_SECRET`
- `DJI_APP_LICENSE`
- `DJI_HTTP_BASE_URL`
- `DJI_MQTT_*`
- `DJI_MQTT_DEFAULT_TOPICS`

这意味着后续真实联调无需再改代码或 compose 结构，只需要补真实值即可。

### 3.2 新增环境模板与环境工具脚本

本轮新增：

- `.env.dji.example`
- `scripts/load-dji-env.sh`
- `scripts/load-dji-env.ps1`
- `scripts/dji-env-check.sh`
- `scripts/dji-env-check.ps1`

这些变化的目的是把“真实 DJI 环境接入”从手工操作收敛为标准化步骤，降低联调误配风险。

---

## 4. 数据库变化

截至当前 1.0 收口阶段，本轮未单独引入新的数据库结构迁移清单作为正式 1.0 变更点。  
当前更主要的变化集中在：

- 已有任务审计、状态审计、流统计、遥测、Cloud / MQTT 处理链的使用与联调方式；
- 以及围绕这些已有表结构的脚本化验证能力增强。

如果后续定版前再引入明确的 schema 变更，应补充到本节并同步更新回滚说明。

---

## 5. 联调要求变化

### 5.1 新增或增强的联调入口

本轮新增 / 增强的核心联调脚本包括：

- `scripts/cloud-status-smoke.sh`
- `scripts/cloud-status-smoke.ps1`
- `scripts/dji-p0-live-smoke.sh`
- `scripts/dji-p0-live-smoke.ps1`
- `scripts/task-command-e2e-smoke.sh`
- `scripts/task-command-e2e-smoke.ps1`
- `scripts/task-monitoring-e2e-smoke.sh`
- `scripts/task-monitoring-e2e-smoke.ps1`
- `scripts/smoke-all.sh`
- `scripts/smoke-all.ps1`

同时补充了：

- `CLOUD_SMOKE_PROFILE=live` 统一入口模式；
- npm 脚本形式的 smoke 入口；
- Bash / PowerShell 双栈验收路径。

### 5.2 联调方式变化

当前推荐联调顺序为：

1. 基础离线联调：主流程 / 监控 / 指令闭环
2. 真实环境预检：`dji-env-check`
3. 环境加载：`load-dji-env`
4. 服务启动：`deploy-all`
5. 真实 DJI 联调：`dji-p0-live-smoke`

这比之前“人工逐个接口试”的方式更标准，也更适合团队复用。

---

## 6. 文档变化

本轮新增或重点更新的文档包括：

- `docs/V1_RELEASE_TASKS.md`
- `docs/V1_STATUS_REPORT.md`
- `docs/V1_RELEASE_NOTES.md`
- `docs/V1_CHANGELOG.md`
- `docs/DJI_CLOUD_P0_LIVE_VERIFICATION.md`

其中：

- `V1_RELEASE_TASKS.md` 负责收口与门槛判断；
- `V1_STATUS_REPORT.md` 负责对内状态同步；
- `V1_RELEASE_NOTES.md` 负责版本说明口径；
- `V1_CHANGELOG.md` 负责模块与配置变化汇总；
- `DJI_CLOUD_P0_LIVE_VERIFICATION.md` 负责真实联调执行说明。

---

## 7. 当前变更的发布影响

从发布影响看，本轮变更主要带来三类效果：

### 7.1 正向影响

- 1.0 收口工作从“零散推进”变成“可围绕清单和脚本执行”；
- 关键主链路已具备离线复验能力；
- 真实 DJI 联调已具备标准化入口；
- 发布口径与真实状态已被文档化，不容易误导。

### 7.2 风险边界

- 真实 DJI Cloud / MQTT / Dock 仍未完成最终环境留证；
- AI 仍未作为 1.0 真实服务能力承诺；
- 因此不建议把本轮变更解读为“所有外部能力都已上线”。

### 7.3 对测试与评审的要求

测试和评审应重点关注：

- 主流程离线链是否仍然稳定；
- 监控联动与指令回执脚本是否持续可执行；
- 文档口径是否继续与实现保持一致；
- 真实 DJI 环境到位后能否快速切到 live 验收。

---

## 8. 一句话总结

本轮 1.0 变更的本质，不是新增大量对外可见功能，而是**把主流程、监控联动、任务控制与真实 DJI 接入准备工作系统性收口为可验证、可交付、可继续推进真实验收的一版基础版本**。
