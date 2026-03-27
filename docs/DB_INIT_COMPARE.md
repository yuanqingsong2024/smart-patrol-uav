# 数据库初始化脚本对照与迁移（cloud_sample.sql）

本文档用于对照 DJI Cloud API Demo 的初始化脚本（`cloud_sample.sql`）与当前平台结构，形成迁移计划。

## 1. 对照范围
- 组织/工作空间相关表
- 设备/任务/媒体相关表
- 回调/日志相关表

## 2. 对照步骤（建议）
1. 获取 `cloud_sample.sql` 官方脚本
2. 与 `docs/DB_SCHEMA.sql` / `docs/DB_SCHEMA.md` 对比
3. 记录缺失表与字段差异
4. 形成迁移脚本或映射适配

## 3. 输出物
- 差异清单（表/字段/索引）
- 迁移脚本（增量）
- 风险与兼容说明
