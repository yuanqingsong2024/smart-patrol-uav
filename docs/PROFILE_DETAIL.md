# 个人中心详细拆解

本文档补充个人信息与消息模块字段示例。

## 1. 个人信息字段
- `userId` `name` `phone` `email`
- `avatarUrl` `department`

示例：
```json
{
  "userId": "u_001",
  "name": "管理员",
  "phone": "13800000000",
  "email": "admin@example.com",
  "avatarUrl": "https://cdn/avatar.png",
  "department": "运维"
}
```

## 2. 消息字段
- `messageId` `title` `content`
- `status`：`unread` | `read`
- `createdAt`

示例：
```json
{
  "messageId": "msg_001",
  "title": "系统通知",
  "content": "任务已完成",
  "status": "unread",
  "createdAt": "2026-01-10T09:00:00+08:00"
}
```

## 3. 验收要点
- 已读状态准确
- 信息更新立即生效
