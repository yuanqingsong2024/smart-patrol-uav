# 权限矩阵（按钮级）

本文档列出模块级与按钮级权限建议，便于前后端统一。

## 1. 权限命名规则
- 模块.动作，如 `task.view`、`task.cancel`

## 2. 模块权限矩阵

### 2.1 首页大屏
- `dashboard.view`

### 2.2 计划管理
- `plan.view`
- `plan.create`
- `plan.update`
- `plan.delete`
- `plan.approve`

### 2.3 任务管理
- `task.view`
- `task.cancel`
- `task.retry`
- `task.pause`
- `task.resume`

### 2.4 设备管理
- `device.view`
- `device.create`
- `device.update`
- `device.delete`
- `device.bind`

### 2.5 人员设备
- `pilot.view`
- `pilot.create`
- `pilot.update`
- `pilot.delete`
- `pilot.assign`

### 2.6 资源/媒体库
- `media.view`
- `media.upload`
- `media.delete`

### 2.7 客户管理
- `customer.view`
- `customer.create`
- `customer.update`
- `customer.delete`

### 2.8 系统管理
- `org.manage`
- `project.manage`
- `user.manage`
- `role.manage`
- `log.view`

### 2.9 个人中心
- `profile.view`
- `profile.update`
- `profile.password`

### 2.10 算法管理
- `algo.view`
- `algo.update`
- `algo.enable`
- `algo.disable`

## 3. 角色示例
- 管理员：全部权限
- 运维：设备/任务/计划
- 只读：`*.view`
