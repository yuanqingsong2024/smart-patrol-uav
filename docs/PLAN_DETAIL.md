# 计划管理详细拆解

本文档在 `docs/FEATURE_DESIGN.md` 基础上，对“计划管理”做更细的业务拆解、字段字典与接口示例。

## 1. 计划生命周期与状态
建议状态流转：
- `draft` 草稿
- `pending_review` 待审核
- `approved` 审核通过
- `rejected` 审核驳回
- `disabled` 已停用
- `archived` 已归档

规则建议：
- `draft` → 提交后进入 `pending_review`
- `pending_review` → 通过为 `approved`，驳回为 `rejected`
- `approved` 可停用为 `disabled`
- `disabled` 可恢复为 `approved`
- `rejected` 需修改后重新提交审核

## 2. 计划关联关系
- 计划与航线：一对一（`routeId`）
- 计划与设备：一对多（`deviceIds`）
- 计划与飞手：一对多（`pilotIds`）
- 计划与项目/区域：一对一（`projectId`、`regionId`）
- 计划与任务：一对多（由排程生成任务）

## 3. 排程规则模型
建议字段：
- `frequency`：`once` | `daily` | `weekly` | `monthly`
- `interval`：间隔值（如每 2 天）
- `daysOfWeek`：`1-7`（周一到周日）
- `daysOfMonth`：`1-31`
- `startDate`：开始日期
- `endDate`：结束日期（可选）
- `timeWindow`：执行时间窗口（如 `08:00-18:00`）
- `timezone`：时区（默认 `Asia/Shanghai`）
- `maxRuns`：最大执行次数（可选）

## 4. 冲突与校验规则
- 时间冲突：同一设备/飞手在同一时间窗口不可重复执行
- 资源占用：设备离线、飞手不可用时不可提交
- 航线冲突：同区域/同机场多计划冲突提示
- 时间范围：`startDate` 不得晚于 `endDate`
- 规则完整性：`weekly` 必须有 `daysOfWeek`

## 5. 字段字典（核心）
计划基础：
- `planId`：计划 ID
- `name`：计划名称
- `status`：状态
- `projectId`：项目 ID
- `regionId`：区域 ID
- `routeId`：航线 ID
- `deviceIds`：设备列表
- `pilotIds`：飞手列表
- `scheduleRule`：排程规则对象
- `createdAt` `updatedAt`：时间戳

审核记录：
- `approvalId`：审批 ID
- `planId`：计划 ID
- `result`：`approved` | `rejected`
- `reason`：驳回原因（可选）
- `reviewerId`：审核人
- `reviewedAt`：审核时间

## 6. 接口请求/响应示例

### 6.1 新增计划
`POST /api/plans`

请求示例：
```json
{
  "name": "日常巡检计划",
  "projectId": "p_001",
  "regionId": "r_001",
  "routeId": "rt_001",
  "deviceIds": ["d_001", "d_002"],
  "pilotIds": ["u_1001"],
  "scheduleRule": {
    "frequency": "weekly",
    "interval": 1,
    "daysOfWeek": [1, 3, 5],
    "startDate": "2026-01-01",
    "endDate": "2026-06-30",
    "timeWindow": "08:00-18:00",
    "timezone": "Asia/Shanghai"
  }
}
```

响应示例：
```json
{
  "planId": "pl_1001",
  "status": "pending_review"
}
```

### 6.2 计划审核
`POST /api/plans/{planId}/approve`

响应示例：
```json
{
  "planId": "pl_1001",
  "status": "approved"
}
```

### 6.3 计划驳回
`POST /api/plans/{planId}/reject`

请求示例：
```json
{
  "reason": "设备不可用，需调整计划"
}
```

### 6.4 排程预览
`GET /api/plans/{planId}/schedule`

响应示例：
```json
{
  "planId": "pl_1001",
  "nextRunAt": "2026-01-03T09:00:00+08:00",
  "window": "08:00-18:00",
  "conflicts": []
}
```

## 7. 前端表单与校验要点
- 必填：计划名称、航线、设备、飞手、排程规则
- 审核后修改：触发重新审核流程
- 时间控件：起止日期与时间窗口校验
- 冲突提示：实时显示可用性结果

## 8. 验收要点
- 计划提交进入待审核
- 审核通过后可生成排程
- 冲突规则提示准确
- 审核记录可追溯

## 9. 排程生成算法（建议）
目标：根据 `scheduleRule` 生成未来一段时间的“执行实例”，用于任务生成与冲突预览。

步骤建议：
1. 解析规则：`frequency`、`interval`、`daysOfWeek`、`daysOfMonth`。
2. 定义边界：从 `startDate` 到 `endDate`，若 `endDate` 为空则使用预览窗口（如 30 天）。
3. 生成日期序列：
   - `once`：仅生成 `startDate` 当天。
   - `daily`：按 `interval` 天生成。
   - `weekly`：在每周的 `daysOfWeek` 上生成。
   - `monthly`：在 `daysOfMonth` 上生成。
4. 应用 `timeWindow`：生成 `windowStart` 与 `windowEnd`（日期 + 时间）。
5. 限制 `maxRuns`：超出则截断。
6. 以时区 `timezone` 生成最终 `runAt` 时间。

输出建议字段：
- `scheduleId` `planId`
- `runAt`（执行时间）
- `windowStart` `windowEnd`
- `status`（`scheduled`/`conflict`/`skipped`）

## 10. 冲突检测策略（建议）
冲突类型：
- 设备冲突：同一设备在 `window` 内已有其他任务/计划
- 飞手冲突：同一飞手在 `window` 内已有任务
- 机场冲突：同一机场在 `window` 内任务过载
- 航线冲突：同区域/同航线并发过多

检测规则：
- 时间窗口重叠：`a.start < b.end` 且 `b.start < a.end`
- 可配置缓冲区：任务前后各 +5~10 分钟
- 冲突输出：`conflicts = [{ type, targetId, reason }]`

优先级建议：
- 高优先级计划可覆盖低优先级（需记录覆盖日志）

## 11. 任务生成策略（建议）
策略：
- 滚动生成：每天生成未来 N 天任务（如 7 天）
- 幂等键：`planId + runAt` 防止重复生成
- 审核后生成：仅 `approved` 状态计划生成任务
- 停用/驳回：停止生成并取消未来未执行任务

生成任务字段：
- `taskId` `planId` `routeId` `deviceId` `pilotId`
- `runAt` `windowStart` `windowEnd`
- `status` 默认 `pending`

## 12. 接口补充（建议）
### 12.1 排程预览（含冲突）
`GET /api/plans/{planId}/schedule`

响应示例：
```json
{
  "planId": "pl_1001",
  "items": [
    {
      "scheduleId": "sc_001",
      "runAt": "2026-01-03T09:00:00+08:00",
      "windowStart": "2026-01-03T08:00:00+08:00",
      "windowEnd": "2026-01-03T18:00:00+08:00",
      "status": "conflict",
      "conflicts": [
        { "type": "device", "targetId": "d_001", "reason": "time overlap" }
      ]
    }
  ]
}
```

### 12.2 触发任务生成
`POST /api/plans/{planId}/generate`

响应示例：
```json
{
  "planId": "pl_1001",
  "generated": 5
}
```
