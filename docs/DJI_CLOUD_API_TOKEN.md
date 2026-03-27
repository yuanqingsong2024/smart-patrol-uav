# DJI Cloud API Access Token 获取与刷新机制

本文档定义 Access Token 获取、缓存、刷新与时钟偏差处理的策略，用于平台对接 Cloud API。

## 1. 基本原则
- Token 属于短期凭据，需要缓存与自动刷新
- 避免并发刷新导致的风暴（加锁/单飞）
- 提前刷新（预留缓冲）降低过期风险

## 2. 获取与刷新流程（建议）
1. 读取缓存 Token（带过期时间）
2. 若 Token 未过期且距离过期 > 预刷新阈值，直接使用
3. 若 Token 即将过期或已过期，进入刷新流程：
   - 获取分布式锁（如 Redis lock）
   - 二次检查缓存（避免重复刷新）
   - 请求 Cloud API 生成新 Token
   - 写入缓存并释放锁

## 3. 缓存与并发刷新锁
建议缓存字段：
- `accessToken`
- `expiresAt`（UTC 时间戳）
- `issuedAt`

锁建议：
- 锁 Key：`dji:token:lock`
- 锁 TTL：10~30 秒
- 单飞策略：锁未获取时，短暂等待后重试缓存读取

## 4. 时钟偏差与预刷新
建议设置预刷新阈值：
- `refreshAheadSeconds`：60~180 秒

时钟偏差处理：
- 若平台与 DJI 服务器存在时钟偏差，使用 `expiresAt - skew` 作为实际过期时间
- 在日志中记录 Token 过期时间与当前时间差，便于排查

## 5. 失败与降级
- 刷新失败时保留旧 Token（若仍未过期）
- 连续失败触发告警
- 超过最大重试次数返回错误并中断调用

## 6. 建议配置项
```
DJI_TOKEN_REFRESH_AHEAD_SECONDS=120
DJI_TOKEN_LOCK_TTL_SECONDS=20
DJI_TOKEN_MAX_RETRY=3
```

