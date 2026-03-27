# 资源/媒体库详细拆解

本文档补充上传链路、预览签名与存储结构，并给出关键字段与接口示例。

## 1. 上传链路（当前实现）
流程：
1. 客户端请求上传凭证
2. 客户端将文件上传至后端上传接口
3. 服务端落盘并写入媒体索引
4. 服务端生成预览地址

## 2. 预览签名策略（当前实现）
- 预览地址使用签名 URL（由 `media.preview.secret` 控制）
- 默认有效期 10 分钟（可配置）
- 视频预览地址仍由后端生成并统一下发

## 3. 存储结构（当前实现）
当前实现默认存放在本地目录（`media.storage.root`），对象 Key 使用日期前缀自动生成：
```
{yyyyMMdd}/{uuid}_{fileName}
```

建议字段：
- `bucket`：存储桶
- `objectKey`：对象路径
- `size`：文件大小
- `mimeType`：类型

## 4. 字段字典（核心）
- `mediaId`：资源 ID
- `type`：`image` | `video` | `report`
- `name`：文件名
- `size`：大小
- `url`：原始地址
- `previewUrl`：预览地址
- `expiresAt`：预览到期时间

报告类型补充：
- `type=report`：无人机巡检报告（PDF/HTML）
- `sourceId`：关联任务或报告 ID

## 5. 接口示例

### 5.1 获取上传凭证
`POST /api/media/upload/credentials`

响应示例：
```json
{
  "uploadUrl": "/api/media/upload",
  "method": "POST",
  "uploadId": "u_001",
  "signature": "..."
}
```

### 5.2 上传文件
`POST /api/media/upload`（`multipart/form-data`）

请求示例：
```json
{
  "file": "<binary>",
  "uploadId": "u_001",
  "signature": "..."
}
```

响应示例：
```json
{
  "mediaId": "m_001",
  "status": "stored"
}
```

### 5.3 上传回调（可选）
`POST /api/media/upload/callback`

### 5.4 获取预览地址
`GET /api/media/{id}/preview`

响应示例：
```json
{
  "url": "/api/media/preview?id=xxx&expires=...&token=...",
  "expiresAt": "2026-01-10T10:00:00+08:00"
}
```

## 6. 验收要点
- 上传后可在列表中看到记录
- 预览链接可访问且过期失效
- 删除资源后不可访问
