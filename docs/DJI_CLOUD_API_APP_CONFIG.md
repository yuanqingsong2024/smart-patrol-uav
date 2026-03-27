# DJI Cloud API 应用信息配置

本文档记录应用接入所需的关键配置项与落地方式，便于环境化管理与后续运维。

## 1. 配置项清单
应用信息必须完整记录：
- `appId`
- `appKey`
- `appSecret`
- 回调基础地址 `callbackBase`
- 回调路径 `callbackPath`
- `appLicense`（如已下发）

## 2. 环境变量建议
```
DJI_APP_ID=...
DJI_APP_KEY=...
DJI_APP_SECRET=...
DJI_APP_LICENSE=...
DJI_CALLBACK_BASE=https://api.example.com
DJI_CALLBACK_PATH=/api/cloud/callback
```

## 3. 配置落地
- 本地环境：使用 `.env.local` 或私有配置文件
- 测试/生产：使用配置中心或 Secrets 管理
- 禁止在代码库中明文提交

## 4. 验收要点
- 配置项齐全并可加载
- 回调地址与平台配置一致
- `appId/appKey/appSecret` 与 License 匹配
