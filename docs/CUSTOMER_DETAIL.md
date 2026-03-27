# 客户管理详细拆解

本文档补充客户/需求字段字典、接口示例与流程。

## 1. 字段字典（核心）
客户字段：
- `customerId`：客户 ID
- `name`：客户名称
- `status`：状态（`active`/`inactive`）
- `contact`：联系人姓名
- `phone`：联系电话

需求字段：
- `requestId`：需求 ID
- `customerId`：客户 ID
- `priority`：优先级（`low`/`medium`/`high`）
- `status`：状态（`open`/`in_progress`/`closed`）
- `description`：需求描述

## 2. 接口示例

### 2.1 客户列表
`GET /api/customers?status=&keyword=&page=`

响应示例：
```json
{
  "items": [
    {
      "customerId": "c_001",
      "name": "客户A",
      "status": "active",
      "contact": "李四",
      "phone": "13800000000"
    }
  ],
  "page": 1,
  "pageSize": 20,
  "total": 1
}
```

### 2.2 需求列表
`GET /api/customer-requests?status=&customerId=&page=`

响应示例：
```json
{
  "items": [
    {
      "requestId": "r_001",
      "customerId": "c_001",
      "priority": "high",
      "status": "open",
      "description": "新增巡检区域"
    }
  ],
  "page": 1,
  "pageSize": 20,
  "total": 1
}
```

## 3. 交互流程
- 新增客户 → 校验 → 保存
- 新增需求 → 关联客户 → 保存
- 需求状态更新 → 记录进度

## 4. 验收要点
- 客户与需求关联一致
- 需求状态流转可追溯
