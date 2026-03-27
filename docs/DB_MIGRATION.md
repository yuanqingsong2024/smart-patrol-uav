# 数据库建表/迁移与版本管理

本文档定义数据库建表、迁移与版本管理的建议流程，便于开发/测试/生产环境一致性维护。

## 1. 基础约定
- 统一使用 PostgreSQL
- 所有结构变更必须通过迁移脚本版本化
- 禁止手工在生产环境直接改表

## 2. 脚本组织（建议）
建议目录：
```
backend/platform/src/main/resources/db/migration/
  V1__mvp_schema.sql
  V2__plan_management.sql
  V3__mqtt_property_schema.sql
```

已有基线参考：
- `docker/init/01-mvp-schema.sql`
- `docs/DB_SCHEMA.sql`

## 3. 版本命名规范
- `V{版本号}__{说明}.sql`
- 版本号递增，不可回退覆盖
- 说明使用英文或简洁拼写

## 4. 变更流程（建议）
1. 新增迁移脚本（只增量变更）
2. 在测试环境执行迁移
3. 通过 CI/CD 在生产环境执行迁移
4. 记录变更摘要与影响范围

## 5. 回滚策略
- 关键表变更必须提供回滚脚本（如 `R__rollback_xxx.sql`）
- 无法回滚的变更需要数据备份与演练

## 6. 验收要点
- 迁移脚本可重复执行（幂等）
- 生产环境结构与版本一致
- 变更有审计记录
