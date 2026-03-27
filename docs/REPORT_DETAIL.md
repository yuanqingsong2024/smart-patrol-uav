# 报表与统计详细拆解

本文档补充原型中的统计/排行类模块，定义统计口径、筛选维度与接口建议。

## 1. 统计范围（当前实现）
- 飞行统计：飞行次数、飞行时长
- 任务统计：任务完成率、状态分布
- 告警统计：设备异常 + HMS 告警总数
- 设备异常：目标类型为 DEVICE 的异常分布与排行
- 人员统计：飞手任务量与飞行时长排行
- 飞行里程：当前后端未接入真实累计值，默认返回 0

## 1.1 原型名对照
- 飞行统计：飞行次数 / 飞行时长 / 飞行里程
- 任务状态统计：任务状态分布（`pending`/`running`/`paused`/`completed`/`failed`/`canceled`/`suspended`）
- 数据排行：飞手排行 / 设备异常排行

## 2. 统一筛选维度
- `projectId` `regionId`
- `timeRange`（`day`/`week`/`month`/`custom`）
- `startAt` `endAt`

## 3. 数据结构（当前实现）

### 3.1 指标卡
- `flightCount` `flightTime` `flightDistance`
- `taskCount` `taskCompletionRate`
- `alertCount` `deviceExceptionCount`

### 3.2 趋势曲线
字段：
- `timestamp`（按粒度对齐）
- `value`

### 3.3 排行榜
- `rank` `name` `value`

### 3.4 任务状态统计
- `status` `count`

## 4. 接口建议

### 4.1 统计总览
`GET /api/reports/summary`

响应示例：
```json
{
  "flightCount": 120,
  "flightTime": 340,
  "flightDistance": 0,
  "taskCompletionRate": 0.92,
  "alertCount": 18,
  "deviceExceptionCount": 4
}
```

### 4.2 飞行统计趋势
`GET /api/reports/flight-trends?metric=flightTime`

### 4.3 任务状态分布
`GET /api/reports/task-status`

### 4.4 飞手排行
`GET /api/reports/pilot-rank?metric=flightTime`

### 4.5 设备异常排行
`GET /api/reports/device-exception-rank`

### 4.6 指标说明
- `flightCount`：状态为 `COMPLETED` 的任务数
- `flightTime`：任务开始/结束时间差累计分钟数
- `flightDistance`：当前未接入真实累计里程，保留字段返回 0

## 5. 巡检报告（无人机巡检报告）

归属建议：报表模块生成，媒体库负责存储与预览（`type=report`）。

字段（建议）：
- `reportId` `taskId` `deviceId`
- `title` `summary`
- `metrics`（`flightTime` `flightDistance` `alerts`）
- `fileUrl` `previewUrl`
- `createdAt`

接口建议：
- `POST /api/reports/inspection`：生成报告
- `GET /api/reports/inspection/{reportId}`：报告详情
- `GET /api/media?type=report`：在媒体库中查看报告

## 6. 导出（建议）
- 支持 CSV/Excel
- 导出参数与筛选一致

## 7. 验收要点
- 统计口径与时间范围一致
- 页面与导出字段一致
- 未接入指标要明确标识为“暂未接入”，不能伪装为真实值
- 巡检报告可生成并在媒体库预览
