# 航线预演详细拆解

本文档补充风险评分与预演算法建议。

## 1. 风险评分模型（建议）
维度：
- 禁飞区距离
- 高度超限
- 信号覆盖
- 电量余量

评分示例：
- `riskScore`：0-100
- `riskLevel`：`low` | `medium` | `high`

## 2. 预演算法（建议）
- 采样航点 → 计算距离与预计时间
- 根据速度与高度估算电量消耗
- 对禁飞区/限高区域进行碰撞检测
- 输出风险清单与评分

## 3. 接口示例
`POST /api/routes/{routeId}/simulate`
```json
{
  "totalDistance": 1200,
  "totalTime": 900,
  "batteryUsage": 35,
  "riskScore": 28,
  "riskLevel": "low",
  "riskList": []
}
```

## 4. 验收要点
- 风险评分与规则一致
- 风险列表可定位
