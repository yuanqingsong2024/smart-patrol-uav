# 缓存与指标策略细化

本文档对缓存策略、指标采集与刷新频率给出建议方案。

## 1. 缓存策略（Redis）

### 1.1 缓存对象
- 登录会话与 Sa-Token
- 在线设备/飞手状态
- 首页大屏 KPI 与趋势数据
- 权限与菜单树

### 1.2 TTL 建议
- Token/Session：1~7 天
- 在线状态：1~5 分钟
- KPI 指标：30~60 秒
- 趋势数据：60~300 秒
- 权限/菜单：1~24 小时

### 1.3 缓存键规范
示例：
- `auth:token:{userId}`（Sa-Token）
- `device:online:{deviceId}`
- `dashboard:summary:{projectId}:{range}`
- `dashboard:trends:{projectId}:{range}:{metric}`
- `perm:menu:{userId}`

### 1.4 失效与更新规则（建议）
- 设备状态变更：删除 `device:online:*` 与相关 KPI 缓存
- 任务状态变更：删除 `dashboard:summary:*`、`dashboard:trends:*`
- 权限/角色调整：删除 `perm:menu:{userId}` 并触发权限刷新
- 计划/任务创建：刷新列表类缓存（如有）

## 2. 指标采集策略

### 2.1 采集来源
- 数据库聚合（任务/设备/告警）
- 时序统计（轨迹/遥测）
- 事件流统计（告警/状态变更）

### 2.2 刷新频率
- 首页 KPI：30~60 秒
- 地图点位：5~10 秒
- 告警流：实时（ws）
- 任务监控遥测：1 秒内

## 3. 降级策略
- Redis 不可用时回退 DB 查询
- ws 断线时回退定时轮询

## 4. 验收要点
- 缓存命中率稳定
- 指标刷新延迟可接受
