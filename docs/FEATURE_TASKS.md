# 功能开发任务清单（前端 / 后端 / 接口）

本文档基于 `docs/FEATURE_DESIGN.md` 拆解核心功能的开发任务，按前端、后端与接口层整理。

## 1. 首页大屏展示

### 1.1 前端任务
- 大屏布局：`DashboardLayout` 栅格布局与缩放适配
- 过滤条：`FilterBar`（项目/区域/时间/刷新）
- KPI 组件：`KPIGrid` 指标卡与加载态
- 地图组件：`MapPanel` 图层切换/点位渲染/联动
- 任务概览：`TaskOverviewPanel` 列表 + 状态分布
- 设备概览：`DeviceOverviewPanel` 在线率 + 异常列表
- 告警流：`AlertStreamPanel` 实时告警与处置入口
- 趋势图：`TrendCharts` 多指标切换与时间粒度
- 公共：加载/空态/错误态、更新时间与 ws 状态提示

### 1.2 后端任务
- 汇总服务：总览指标、任务/设备/告警统计聚合
- 地图数据服务：设备点位、任务轨迹、区域图层
- 趋势数据服务：按时间粒度聚合任务/告警/飞行时长
- 实时推送：告警/状态变更事件广播
- 权限过滤：按项目/组织过滤数据

### 1.3 接口与契约
- 定义接口与返回结构：`summary` `tasks` `devices` `alerts` `trends` `map`
- 约定时间粒度参数：`day` `week` `month` 等
- ws 事件类型：`alert_created` `device_status_changed` `task_status_changed`
- 错误码与降级策略：单模块失败不影响页面

## 2. 任务监控 / 虚拟座舱

### 2.1 前端任务
- 任务头部：`TaskHeader` 状态/进度/预计时间
- 视频区：`VideoGrid` 布局切换/主画面/断流提示
- 遥测面板：`TelemetryPanel` 实时指标与异常提示
- 轨迹地图：`MapTrackPanel` 规划航线/轨迹/禁飞区
- 指令控制：`CommandPanel` 二次确认/禁用状态
- 告警处置：`AlertPanel` 告警列表/处理记录
- 任务切换：`TaskSwitchList` 快速切换任务
- 回放时间轴：`PlaybackTimeline` 时间拖动/倍速控制

### 2.2 后端任务
- 任务详情与状态查询
- 遥测数据通道：ws 推送 + 轮询备用
- 视频流信息管理：主备流/协议/延迟统计
- 轨迹服务：实时轨迹与历史回放
- 指令下发与回执：控制指令记录、结果回写
- 告警服务：任务级告警查询与处置记录
- 权限控制：指令权限与审计日志

### 2.3 接口与契约
- 任务详情结构：`taskId` `status` `progress` `eta`
- 遥测结构：位置/高度/速度/航向/电量/信号
- 视频流结构：`streamId` `protocol` `bitrate` `latency`
- 指令结构：`commandType` `payload` `result` `operator`
- 回放参数：`startAt` `endAt` `step` `speedRate`
- ws 事件：`telemetry_update` `command_result` `alert_created`

## 3. 航线预演

### 3.1 前端任务
- 航线头部：`RouteHeader` 基础信息展示
- 航点列表：`WaypointList` 定位与高亮
- 预演地图：`PreviewMap` 航线/航点/禁飞区
- 规则校验：`ConstraintPanel` 风险提示
- 播放控制：`PreviewControls` 播放/暂停/倍速/单步
- 结果汇总：`SimulationSummary` 距离/时间/电量/风险
- 报告导出：`ReportActions` 生成/下载/关联计划

### 3.2 后端任务
- 航线基础数据与航点查询
- 约束规则服务：限高/禁飞/地理围栏
- 预演计算服务：距离/时间/电量/风险评估
- 预演结果缓存与复用
- 报告生成与存档

### 3.3 接口与契约
- 航点结构：`index` `lat` `lng` `altitude` `speed` `action`
- 规则结构：`maxAltitude` `noFlyZones` `geoFence`
- 预演结果：`totalDistance` `totalTime` `batteryUsage` `riskList`
- 报告结构：摘要 + 风险清单 + 估算数据

## 4. 设备管理

### 4.1 前端任务
- 飞行器列表：筛选/排序/状态徽标
- 设备详情：基础信息/维护记录/绑定关系
- 机场管理：列表/详情/新增编辑
- 厂商管理：列表/新增编辑/删除
- 关联设备：绑定/解绑弹窗与校验

### 4.2 后端任务
- 设备 CRUD 与状态同步
- 机场 CRUD 与位置管理
- 厂商档案与型号维护
- 设备绑定关系与冲突校验
- 设备详情聚合（状态/维护/绑定）

### 4.3 接口与契约
- 设备结构：`deviceId` `model` `sn` `status` `airportId`
- 机场结构：`airportId` `name` `location` `status`
- 厂商结构：`vendorId` `name` `contact`
- 绑定结构：`bindingId` `deviceId` `targetId` `type`

## 5. 人员设备

### 5.1 前端任务
- 飞手管理：列表/筛选/证照状态
- 飞手详情：证照/状态/分配记录
- 人员查看：详情信息与联系方式
- 分配操作：任务/设备分配与解除

### 5.2 后端任务
- 飞手 CRUD 与证照管理
- 分配关系维护与冲突校验
- 人员详情聚合（任务/设备）

### 5.3 接口与契约
- 飞手结构：`pilotId` `name` `licenseNo` `status`
- 分配结构：`assignmentId` `pilotId` `taskId` `deviceId`
- 人员结构：`staffId` `name` `phone` `role`

## 6. 计划管理

### 6.1 前端任务
- 计划列表：筛选/分页/状态标签
- 计划详情：航线/设备/人员/时间窗口
- 计划审核：通过/驳回与原因填写
- 排程编辑：周期规则与冲突提示

### 6.2 后端任务
- 计划 CRUD 与状态流转
- 审核流程与记录
- 排程规则解析与冲突校验
- 计划与任务关联

### 6.3 接口与契约
- 计划结构：`planId` `name` `status` `scheduleRule`
- 审核结构：`approvalId` `planId` `result` `reason`
- 排程结构：`scheduleId` `planId` `nextRunAt` `window`

## 7. 任务管理

### 7.1 前端任务
- 任务列表：筛选/分页/状态标签
- 任务详情：设备/人员/航线/执行记录
- 轨迹与回放入口
- 历史数据与告警记录
- 取消/重试操作与确认

### 7.2 后端任务
- 任务 CRUD 与状态流转
- 计划生成任务逻辑
- 任务取消/重试与日志
- 轨迹与历史数据服务

### 7.3 接口与契约
- 任务结构：`taskId` `status` `planId` `deviceId` `pilotId`
- 轨迹结构：`taskId` `points` `startAt` `endAt`
- 历史结构：`taskId` `result` `alerts`

## 8. 资源/媒体库管理

### 8.1 前端任务
- 资源统计卡片与筛选
- 资源列表（图片/视频/报告）
- 资源预览弹窗（图片/视频）
- 资源上传与入库

### 8.2 后端任务
- 资源元数据管理与列表查询
- 预览地址生成与权限校验
- 上传入库与存储索引
- 删除与关联校验

### 8.3 接口与契约
- 资源结构：`mediaId` `type` `name` `size` `url`
- 统计结构：`total` `imageCount` `videoCount`
- 预览结构：`previewUrl` `expiresAt`

## 9. 客户管理

### 9.1 前端任务
- 客户列表与详情
- 客户需求列表与状态
- 新增/编辑客户与需求

### 9.2 后端任务
- 客户 CRUD 与状态管理
- 需求 CRUD 与关联校验

### 9.3 接口与契约
- 客户结构：`customerId` `name` `status` `contact`
- 需求结构：`requestId` `customerId` `priority` `status`

## 10. 系统管理

### 10.1 前端任务
- 组织/项目列表与编辑
- 用户列表与启用/禁用
- 角色列表与权限配置
- 操作/登录日志列表

### 10.2 后端任务
- 组织/项目 CRUD
- 用户管理与禁用流程
- 角色权限与校验
- 日志查询与过滤

### 10.3 接口与契约
- 组织结构：`orgId` `name` `parentId`
- 项目结构：`projectId` `name` `status`
- 用户结构：`userId` `name` `status` `roleIds`
- 角色结构：`roleId` `name` `permissions`

## 11. 个人中心

### 11.1 前端任务
- 消息列表与已读状态
- 消息详情展示
- 个人信息表单
- 修改密码流程

### 11.2 后端任务
- 消息查询与已读标记
- 个人信息更新
- 密码修改与安全校验

### 11.3 接口与契约
- 消息结构：`messageId` `title` `status` `createdAt`
- 个人信息结构：`userId` `name` `phone` `email`

## 12. 算法管理

### 12.1 前端任务
- 算法列表/详情
- 启停操作与状态提示
- 参数配置表单

### 12.2 后端任务
- 算法 CRUD 与版本管理
- 启停状态流转
- 配置校验与下发

### 12.3 接口与契约
- 算法结构：`algoId` `name` `version` `status`
- 配置结构：`configId` `algoId` `params`

## 13. 登录/系统界面

### 13.1 前端任务
- 登录表单与校验
- 作品介绍页面展示
- 主框架导航与布局

### 13.2 后端任务
- 登录鉴权与 Sa-Token 管理
- 用户信息接口
- 系统版本信息接口

### 13.3 接口与契约
- 登录结构：`token`（Sa-Token）`user` `permissions`
- 用户结构：`userId` `name` `roles`

## 14. 共享与基础设施

### 14.1 前端任务
- 全局数据加载与错误处理规范
- ws 管理与断线重连策略
- 权限路由与按钮级权限控制

### 14.2 后端任务
- 统一鉴权与数据隔离
- ws 网关与事件分发
- 审计日志与操作记录

### 14.3 接口与契约
- 统一错误码与错误结构
- ws 连接协议与心跳机制
