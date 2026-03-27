# 数据库索引/分区策略细化

本文档补充核心表索引优化与时序分区策略建议。

## 1. 核心索引建议

### tasks
- `idx_tasks_status`（status）
- `idx_tasks_plan`（plan_id）
- `idx_tasks_device`（device_id）

### plans
- `idx_plans_status`（status）
- `idx_plans_project`（project_id）

### task_tracks / task_telemetry
- `(task_id, ts)` 复合索引
- 可按 `ts` 分区/Hypertable

### media
- `idx_media_type`（type）
- `idx_media_project`（project_id）

## 2. 分区策略（TimescaleDB）
- `task_tracks` / `task_telemetry` 以 `ts` 为分区键
- `task_events` / `op_logs` / `login_logs` 以 `created_at` 为分区键

## 3. 分区时间粒度
- 高频数据：chunk 1 天或 7 天
- 日志数据：chunk 7 天或 30 天

## 4. 验收要点
- 常见查询（近 7 天）性能稳定
- 历史分区可压缩与清理
