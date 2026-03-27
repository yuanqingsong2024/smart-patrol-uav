# Sa-Token 集成说明（建议）

本文档补充登录鉴权使用 Sa-Token 的集成方式与关键配置。

## 1. 登录流程
1) 前端提交账号/密码 → `POST /api/auth/login`  
2) 后端校验成功后执行 `StpUtil.login(userId)`  
3) 返回 `token` 与用户信息  

## 2. 会话模式与存储
- 会话模式：Token 模式  
- Token 存储：Redis（推荐）  
- Token 超时：2~24 小时（可配置）  
- 活跃刷新：启用滑动过期  

## 3. 并发与踢人策略
- 允许多端登录（可配置）  
- 超过限制时踢人策略：后登录踢前登录  

## 4. 权限与注解
- 接口权限注解：`@SaCheckPermission("task.manage")`  
- 角色注解：`@SaCheckRole("admin")`  
- 细粒度按钮级权限由前端判定  

## 5. 退出与失效
- 退出：`StpUtil.logout()`  
- 强制下线：`StpUtil.kickout(userId)`  

## 6. 前端使用建议
- Token 存储在 `localStorage` 或 `cookie`  
- 每次请求带 `Authorization` 头  
- 401/403 统一跳转登录页  

## 7. 验收要点
- 登录后 token 可用且有效期生效  
- 权限注解拦截正确  
- 踢人策略符合配置  
