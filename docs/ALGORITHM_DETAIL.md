# 算法管理详细拆解

本文档补充算法参数结构、灰度策略与版本回滚建议。

## 0. 算法库与实例（建议）

### 算法库（Library）
字段：
- `libraryId` `name` `vendor`
- `version` `status`（`active`/`inactive`）
- `createdAt`

### 算法实例（Instance）
字段：
- `instanceId` `libraryId`
- `name` `status`（`running`/`stopped`）
- `projectId` `regionId`
- `createdAt`

## 0.1 基本流程
- 新增算法库 → 上传/登记版本 → 生成可用库
- 新增实例 → 选择算法库 → 绑定项目/区域 → 启动
- 停止实例 → 保留配置与日志

## 1. 参数结构（建议）
配置对象：
- `thresholds`：阈值集合
- `labels`：输出标签
- `minScore`：最小置信度

示例：
```json
{
  "thresholds": { "alarm": 0.8, "warning": 0.6 },
  "labels": ["person", "vehicle"],
  "minScore": 0.5
}
```

## 2. 灰度策略（建议）
- `trafficPercent`：灰度流量百分比
- `scope`：项目/区域范围
- `duration`：灰度时间窗口

## 3. 版本回滚（建议）
- 支持按版本回退到上一稳定版本
- 回滚记录写入审计日志

## 4. 接口示例
`PUT /api/algorithms/{algoId}/config`
```json
{
  "params": { "minScore": 0.6 },
  "trafficPercent": 30
}
```

### 4.1 算法库
`GET /api/algorithm-libraries`

`POST /api/algorithm-libraries`

### 4.2 算法实例
`GET /api/algorithm-instances?projectId=&status=`

`POST /api/algorithm-instances`

`POST /api/algorithm-instances/{instanceId}/start`

`POST /api/algorithm-instances/{instanceId}/stop`

## 5. 验收要点
- 配置生效可验证
- 灰度范围与比例生效
- 回滚记录可追溯
- 算法库版本可追溯
- 实例启停状态准确
