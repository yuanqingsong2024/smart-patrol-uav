# release/1.0.0-rc PR 草稿

## PR 标题

`prepare 1.0.0 release candidate baseline`

## PR 描述

### 背景

本次 PR 用于建立 `1.0.0` 候选版冻结基线，对应分支为 `release/1.0.0-rc`。  
目标不是宣告 1.0 已正式满足全部发布门槛，而是将当前已经完成的离线闭环、联调入口、发布材料与 DJI 真实链路准备工作固化为一个可评审、可继续补验的候选版基线。

### 本次纳入内容

#### 1. Cloud / MQTT / Dock 候选版准备能力

- 增强 `/api/cloud/status` 观察字段
- 接通 Cloud MQTT 入站消息处理链路
- 补齐 Dock 状态同步相关服务与接口
- 增加 `.env.dji.example`
- 增加 DJI 环境预检、加载与 live smoke 入口
- Docker Compose 支持 `DJI_*` 配置透传

#### 2. 主流程、监控联动与指令闭环离线验收能力

- 新增任务指令闭环 smoke 脚本
- 新增任务监控联动 smoke 脚本
- 修正 WebSocket 鉴权 smoke 断言语义
- 补齐与上述链路相关的测试与服务端支撑代码

#### 3. 1.0 发布材料

- `docs/V1_RELEASE_TASKS.md`
- `docs/V1_STATUS_REPORT.md`
- `docs/V1_RELEASE_NOTES.md`
- `docs/V1_CHANGELOG.md`
- `docs/V1_ROLLBACK.md`
- `docs/DJI_CLOUD_P0_LIVE_VERIFICATION.md`

### 已验证内容

#### 离线已验证

- 主流程 `登录 → 计划 → 任务 → 监控` 可复验
- 任务指令下发 / 回执 / 审计闭环已跑通
- 监控联动（遥测、流心跳、轨迹、回放、WS）已跑通
- 候选版相关 smoke 脚本与文档已补齐

#### 代码 / 构建验证

- `backend/./mvnw -pl platform -DskipTests compile` 已通过
- 定向测试已覆盖 Cloud / Dock 关键链路

### 当前未完成但已准备好的部分

以下内容仍未按“已完成能力”承诺：

- DJI Cloud 真实接入最终留证
- MQTT 真实 Broker 联通留证
- Dock 真实设备状态同步留证
- AI 真实分析服务落地

这些能力当前的准确状态是：

> 代码、配置、脚本、联调入口均已准备，但真实环境验收尚未完成。

### 当前建议口径

本 PR 对应版本应理解为：

> `1.0.0` 候选版 / 冻结版基线，而不是“真实 DJI / AI 完整交付版”。

如果后续真实环境补验通过，可继续在该基线上推进正式版本说明、最终发布动作与 tag。  
如果真实环境补验未通过，也应优先视为外部环境或配置阻塞，而不是直接判定本候选版代码基线失效。

### 评审重点

建议评审重点关注：

1. 当前纳入范围是否符合 `1.0.0` 候选版边界
2. 离线闭环脚本是否足以支撑候选版验收
3. 发布材料口径是否与真实状态一致
4. 是否接受“先冻结候选版、后补真机留证”的推进方式
