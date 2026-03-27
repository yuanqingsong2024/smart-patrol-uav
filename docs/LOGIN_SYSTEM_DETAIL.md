# 登录/系统界面详细拆解

本文档补充登录与作品介绍字段、错误提示与接口示例。

## 1. 登录请求/响应（建议）

### 1.1 登录请求
- `username`
- `password`
- `captcha`（可选）

### 1.2 登录响应
- `token`（Sa-Token）
- `tokenExpireAt`
- `user`
- `permissions`

响应示例：
```json
{
  "token": "satoken-xxx",
  "tokenExpireAt": "2026-01-31T23:59:59+08:00",
  "user": { "userId": "u_001", "name": "管理员" },
  "permissions": ["dashboard.view", "task.view"]
}
```

## 2. 作品介绍字段（建议）
- `productName`
- `version`
- `description`
- `updatedAt`

示例：
```json
{
  "productName": "无人机智能巡检系统2.0",
  "version": "2.0.0",
  "description": "面向 DJI Dock 的智能巡检平台",
  "updatedAt": "2026-01-20"
}
```

## 3. 错误提示（建议）
- 用户名或密码错误
- 账号已禁用
- 验证码错误/过期

## 4. 验收要点
- 登录成功后获取用户信息
- 退出后 token 清理
