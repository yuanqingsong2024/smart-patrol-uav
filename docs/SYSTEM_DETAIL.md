# 系统管理详细拆解

本文档补充权限矩阵、角色映射与日志结构。

## 1. 权限矩阵（建议）
权限示例：
- `dashboard.view`
- `task.view` `task.manage`
- `device.view` `device.manage`
- `plan.manage`
- `user.manage` `role.manage`
- `log.view`

角色示例：
- `admin`：全量权限
- `operator`：任务/设备/计划
- `viewer`：只读

## 1.1 菜单权限与数据权限（建议）
- 菜单权限：控制页面与按钮可见性（`menu.*`）
- 数据权限：控制可见数据范围（`data.*`）

示例：
- `menu.task` `menu.device` `menu.report`
- `data.project.all` `data.project.own`

## 2. 角色-权限映射
结构：
- `roleId`
- `name`
- `permissions`: string[]

示例：
```json
{
  "roleId": "r_admin",
  "name": "管理员",
  "permissions": ["dashboard.view", "task.manage", "user.manage"]
}
```

## 3. 组织与项目管理（建议）

### 组织字段
- `orgId` `name` `parentId`
- `status`（`active`/`inactive`）

### 项目字段
- `projectId` `name` `status`
- `centerLat` `centerLng`（项目中心点）
- `orgId`

### 流程
- 新增组织 → 绑定管理员
- 新增项目 → 选择组织 → 绘制中心点 → 保存
- 加入项目 → 用户被分配到项目与角色

## 4. 用户与角色流程（建议）
- 新增用户：基础信息 + 组织 + 默认角色
- 角色分配：角色可多选，变更需记录审计日志
- 权限变更：即时生效

## 5. 日志结构（建议）
操作日志字段：
- `logId` `operatorId` `action` `targetId` `result` `createdAt`

登录日志字段：
- `logId` `userId` `ip` `device` `createdAt`

操作日志示例：
```json
{
  "logId": "op_001",
  "operatorId": "u_001",
  "action": "disable_user",
  "targetId": "u_002",
  "result": "success",
  "createdAt": "2026-01-10T09:00:00+08:00"
}
```

## 6. 验收要点
- 权限配置即时生效
- 角色变更对用户生效
- 日志查询可筛选与分页
- 项目中心点保存准确
- 数据权限按项目范围生效
