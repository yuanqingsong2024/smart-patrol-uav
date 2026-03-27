# 功能设计文档（首页大屏 / 任务监控 / 航线预演 / 设备管理 / 人员设备 / 计划管理 / 任务管理 / 资源媒体库 / 客户系统个人 / 算法管理 / 登录系统界面）

本文档聚焦原型中核心功能的细化设计，包含模块拆解、接口清单、状态管理、交互流程、异常处理与验收要点。

## 1. 首页大屏展示

### 1.1 模块拆解
- KPI 指标卡：任务数、完成率、告警数、在线设备、飞行时长
- 态势地图：无人机位置、航线/区域、设备/机场点位、告警标记
- 任务概览：进行中/待执行/异常列表、状态分布、快捷入口
- 设备概览：在线率、异常设备、机场/电池/通信状态摘要
- 趋势图表：任务量、告警量、飞行时长趋势与对比
- 实时事件流：告警/事件列表、等级筛选、处置入口

### 1.2 接口清单
- `GET /api/dashboard/summary`：总览指标（任务数/完成率/告警数/在线设备/飞行时长）
- `GET /api/dashboard/tasks`：任务分布（进行中/待执行/异常）+ 列表
- `GET /api/dashboard/devices`：设备在线率/异常清单/机场状态
- `GET /api/dashboard/alerts`：告警统计 + 最近告警列表
- `GET /api/dashboard/trends`：趋势（任务量/告警量/飞行时长）按时间粒度
- `GET /api/dashboard/map`：设备点位/任务轨迹/区域图层
- `WS /ws/dashboard`：实时事件流（告警/状态变更）

### 1.3 状态管理
- 筛选状态：`projectId` `regionId` `timeRange` `autoRefresh`
- 指标状态：`summary` `tasks` `devices` `alerts` `trends` `mapData`
- 实时状态：`alertStream` `lastUpdated` `wsStatus`
- UI 状态：`loading` `errorMap` `fullScreen`

### 1.4 组件拆分
- `DashboardLayout`：大屏栅格布局与响应式缩放
- `FilterBar`：项目/区域/时间筛选 + 刷新控制
- `KPIGrid`：指标卡组
- `MapPanel`：地图与图层切换
- `TaskOverviewPanel`：任务状态统计 + 列表
- `DeviceOverviewPanel`：设备状态统计 + 异常列表
- `AlertStreamPanel`：实时告警流
- `TrendCharts`：趋势图（多指标切换）
- `LastUpdatedBadge`：数据更新时间与 ws 状态

### 1.5 交互流程
- 切换筛选 → 触发全部模块并发拉取 → 更新 `lastUpdated`
- 地图点击设备/任务 → 高亮右侧列表并展示详情浮层
- 告警点击 → 跳转任务监控/设备详情
- 自动刷新 → 定时刷新 + ws 增量更新

### 1.6 异常处理
- 单接口失败：该模块降级显示 `--` 或占位，不影响其他模块
- ws 断开：显示提示 + 自动重连 + 退回定时轮询
- 无数据：显示空状态 + 最近无任务/告警提示
- 权限不足：按项目/组织过滤数据

### 1.7 验收要点
- 筛选联动：任一筛选变更全部模块同步更新
- 地图联动：点击点位联动列表与详情
- 事件联动：告警点击跳转目标页面
- 大屏稳定：刷新/轮播不阻塞 UI，断网提示明确
- 数据一致：KPI 与列表/趋势一致

## 2. 任务监控 / 虚拟座舱

### 2.1 模块拆解
- 任务信息区：任务状态、进度、预计/已用时间
- 实时视频区：多路视频、主画面切换、码率/延迟提示
- 遥测仪表区：高度/速度/航向/电量/信号强度
- 地图轨迹区：实时轨迹、规划航线、返航/禁飞区
- 操作控制区：起降/返航/悬停/暂停/继续/急停
- 告警处置区：告警列表、处置流程、历史记录
- 任务切换区：同机场/同项目任务列表
- 回放时间轴：历史回放与同步轨迹

### 2.2 接口清单
- `GET /api/tasks/{taskId}`：任务详情与状态
- `GET /api/tasks/{taskId}/telemetry`：实时遥测（轮询备用）
- `WS /ws/tasks/{taskId}/telemetry`：遥测推送
- `GET /api/tasks/{taskId}/streams`：视频流列表与参数
- `GET /api/tasks/{taskId}/route`：规划航线与禁飞区
- `GET /api/tasks/{taskId}/track`：历史轨迹/回放数据
- `POST /api/tasks/{taskId}/command`：下发控制指令
- `GET /api/tasks/{taskId}/alerts`：任务告警列表

### 2.3 状态管理
- 任务状态：`taskInfo` `progress` `status` `eta`
- 视频状态：`streams` `activeStreamId` `layout` `latency`
- 遥测状态：`telemetry` `lastTelemetryAt` `telemetryStatus`
- 轨迹状态：`route` `track` `playback` `playhead`
- 操作状态：`commandQueue` `commandResult` `commandLock`
- 告警状态：`alerts` `unhandledCount` `alertFilter`

### 2.4 组件拆分
- `TaskHeader`：任务标题/状态/进度
- `VideoGrid`：四宫格/九宫格 + 主画面切换
- `TelemetryPanel`：高度/速度/航向/电量/信号
- `MapTrackPanel`：实时轨迹/规划航线/禁飞区
- `CommandPanel`：控制按钮 + 二次确认
- `AlertPanel`：告警列表 + 处置记录
- `TaskSwitchList`：任务切换列表
- `PlaybackTimeline`：回放时间轴

### 2.5 交互流程
- 进入监控 → 拉取任务/航线/视频/告警 → 开启遥测 ws
- 切换画面 → 更新布局与主画面焦点
- 下发指令 → 二次确认 → 指令回执 → UI 更新
- 轨迹回放 → 时间轴拖动 → 轨迹/遥测同步
- 告警处置 → 标记处理 → 写入处置记录

### 2.6 异常处理
- 视频断流：自动重连 + 降级提示 + 备用流切换
- 遥测断点：断点标识 + 保留最后值
- 指令失败：回滚按钮状态 + 可重试
- 权限不足：控制区禁用 + 提示文案
- ws 断线：自动重连 + 退化轮询

### 2.7 验收要点
- 任务状态/进度与遥测一致
- 视频可稳定切换主画面与布局
- 指令需确认且有回执反馈
- 轨迹与回放同步无明显漂移
- 告警处置记录可追溯

## 3. 航线预演

### 3.1 模块拆解
- 航线信息区：名称、类型、所属项目/区域
- 航点列表区：序号、坐标、高度、速度、动作
- 预演地图区：航线折线、航点标记、起降点
- 参数校验区：限高/禁飞/电量/距离与时间估算
- 播放控制区：播放/暂停/倍速/单步航点
- 预演结果区：风险提示、耗时/能耗估算、异常点
- 导出与关联：预演报告、关联计划/任务

### 3.2 接口清单
- `GET /api/routes/{routeId}`：航线基础信息
- `GET /api/routes/{routeId}/waypoints`：航点列表与动作
- `GET /api/routes/{routeId}/constraints`：限高/禁飞/地理围栏
- `POST /api/routes/{routeId}/simulate`：预演计算（距离/时间/电量/风险）
- `GET /api/routes/{routeId}/simulation`：预演结果/缓存
- `POST /api/routes/{routeId}/report`：生成预演报告

### 3.3 状态管理
- 航线状态：`routeInfo` `waypoints` `constraints`
- 预演状态：`simulationResult` `playback` `playhead` `speedRate`
- 校验状态：`riskList` `validationErrors`
- 视图状态：`followMode` `cameraMode` `selectedWaypoint`

### 3.4 组件拆分
- `RouteHeader`：航线名称/类型/项目
- `WaypointList`：航点列表与定位
- `PreviewMap`：航线/航点/区域/禁飞区
- `ConstraintPanel`：规则与校验提示
- `PreviewControls`：播放/暂停/倍速/单步
- `SimulationSummary`：距离/时间/电量/风险
- `ReportActions`：导出/关联计划

### 3.5 交互流程
- 进入页面 → 拉取航线/航点/规则
- 点击航点 → 地图定位并高亮
- 触发预演 → 计算结果 → 更新风险清单
- 预演播放 → 跟随视角/自由视角切换
- 导出报告 → 生成并下载/存档

### 3.6 异常处理
- 航点缺失：提示并禁用预演
- 规则冲突：高亮禁飞/限高冲突
- 计算失败：提示原因 + 可重试
- 数据变更：提示重新计算预演

### 3.7 验收要点
- 航点列表与地图一致联动
- 预演结果包含距离/时间/电量估算
- 风险提示清晰可定位
- 播放控制稳定可用
- 报告包含风险清单与估算数据

## 4. 设备管理

### 4.1 模块拆解
- 飞行器管理：设备列表、状态、配置、维护信息
- 机场管理：机场信息、位置、容量、状态
- 设备厂商管理：厂商档案、型号清单
- 关联设备：飞行器与机场/载荷/平台绑定
- 设备查看：设备详情与历史状态

### 4.2 接口清单
- `GET /api/devices?type=drone&status=&keyword=&page=`：飞行器列表
- `POST /api/devices`：新增飞行器
- `GET /api/devices/{deviceId}`：飞行器详情
- `PUT /api/devices/{deviceId}`：更新飞行器
- `DELETE /api/devices/{deviceId}`：删除飞行器
- `GET /api/airports?status=&keyword=&page=`：机场列表
- `POST /api/airports`：新增机场
- `GET /api/airports/{airportId}`：机场详情
- `PUT /api/airports/{airportId}`：更新机场
- `DELETE /api/airports/{airportId}`：删除机场
- `GET /api/vendors?keyword=&page=`：厂商列表
- `POST /api/vendors`：新增厂商
- `PUT /api/vendors/{vendorId}`：更新厂商
- `DELETE /api/vendors/{vendorId}`：删除厂商
- `GET /api/device-bindings?deviceId=&airportId=`：关联关系查询
- `POST /api/device-bindings`：绑定设备
- `DELETE /api/device-bindings/{bindingId}`：解绑设备

### 4.3 状态管理
- 列表状态：`filters` `pagination` `sorter`
- 数据状态：`devices` `airports` `vendors` `bindings`
- 详情状态：`deviceDetail` `airportDetail`
- UI 状态：`loading` `error` `drawerOpen` `dialogOpen`

### 4.4 组件拆分
- `DeviceListTable`：飞行器列表与筛选
- `DeviceDetailPanel`：飞行器详情与维护信息
- `AirportListTable`：机场列表
- `VendorListTable`：厂商列表
- `BindingDialog`：设备绑定/解绑
- `StatusBadge`：设备/机场状态

### 4.5 交互流程
- 列表筛选 → 拉取列表 → 点击进入详情
- 新增/编辑 → 校验 → 保存 → 列表刷新
- 绑定设备 → 选择机场/载荷 → 提交 → 更新详情
- 删除设备 → 二次确认 → 删除成功提示

### 4.6 异常处理
- 设备序列号重复：提示重复并阻止提交
- 绑定冲突：提示当前绑定关系
- 数据延迟：显示上次更新时间
- 删除受限：存在关联关系时禁止删除

### 4.7 验收要点
- 列表筛选与排序生效
- 新增/编辑/删除操作可用
- 绑定关系可见且可更新
- 详情页与列表状态一致

## 5. 人员设备

### 5.1 模块拆解
- 飞手管理：人员列表、证照、状态、分配
- 人员查看：详情信息、历史任务、联系方式

### 5.2 接口清单
- `GET /api/pilots?status=&keyword=&page=`：飞手列表
- `POST /api/pilots`：新增飞手
- `GET /api/pilots/{pilotId}`：飞手详情
- `PUT /api/pilots/{pilotId}`：更新飞手
- `DELETE /api/pilots/{pilotId}`：删除飞手
- `GET /api/pilots/{pilotId}/assignments`：飞手任务/设备分配
- `POST /api/pilots/{pilotId}/assignments`：分配任务/设备
- `GET /api/staff/{staffId}`：人员查看详情

### 5.3 状态管理
- 列表状态：`filters` `pagination`
- 数据状态：`pilots` `pilotDetail` `assignments`
- UI 状态：`loading` `error` `drawerOpen`

### 5.4 组件拆分
- `PilotListTable`：飞手列表与筛选
- `PilotDetailPanel`：飞手详情与证照
- `AssignmentPanel`：分配任务/设备
- `StaffDetailPanel`：人员详情与联系方式

### 5.5 交互流程
- 列表筛选 → 查看详情 → 关联任务/设备
- 新增/编辑飞手 → 校验证照 → 保存
- 分配任务/设备 → 校验状态 → 提交

### 5.6 异常处理
- 证照过期：提示并禁止分配关键任务
- 状态不可用：离岗/禁用不可分配
- 删除受限：存在任务分配时禁止删除

### 5.7 验收要点
- 列表筛选与详情联动正确
- 证照状态提示正确
- 分配与解绑可追溯

## 6. 计划管理

### 6.1 模块拆解
- 计划列表：筛选、状态、执行周期
- 待审核计划：审核队列与审批记录
- 计划详情：航线/设备/人员/时间窗口
- 计划排程：周期规则、执行次数与冲突提示

### 6.2 接口清单
- `GET /api/plans?status=&keyword=&page=`：计划列表
- `POST /api/plans`：新增计划
- `GET /api/plans/{planId}`：计划详情
- `PUT /api/plans/{planId}`：更新计划
- `DELETE /api/plans/{planId}`：删除计划
- `GET /api/plans/pending?keyword=&page=`：待审核计划列表
- `POST /api/plans/{planId}/approve`：计划审核
- `POST /api/plans/{planId}/reject`：计划驳回
- `GET /api/plans/{planId}/schedule`：计划排程信息

### 6.3 状态管理
- 列表状态：`filters` `pagination`
- 数据状态：`plans` `planDetail` `pendingPlans` `schedule`
- UI 状态：`loading` `error` `dialogOpen`

### 6.4 组件拆分
- `PlanListTable`：计划列表与筛选
- `PlanDetailPanel`：计划详情
- `PlanApprovalPanel`：审核与驳回
- `ScheduleRuleEditor`：周期规则配置

### 6.5 交互流程
- 新增/编辑计划 → 校验 → 保存 → 进入待审核
- 审核通过 → 生成排程 → 可触发任务生成
- 审核驳回 → 记录原因 → 计划退回编辑

### 6.6 异常处理
- 时间冲突：提示冲突并阻止提交
- 资源占用：设备/人员不可用提示
- 审核超时：提示状态刷新

### 6.7 验收要点
- 审核流程可追溯
- 排程规则生效且可预览
- 冲突提示准确

## 7. 任务管理

### 7.1 模块拆解
- 任务列表：状态、来源计划、执行窗口
- 任务详情：设备/人员/航线/执行记录
- 任务轨迹：历史轨迹与数据回放
- 任务监控入口：跳转实时监控/虚拟座舱
- 历史数据：任务成果与告警记录

### 7.2 接口清单
- `GET /api/tasks?status=&planId=&keyword=&page=`：任务列表
- `POST /api/tasks`：新增任务（手动）
- `GET /api/tasks/{taskId}`：任务详情
- `PUT /api/tasks/{taskId}`：更新任务
- `DELETE /api/tasks/{taskId}`：删除任务
- `GET /api/tasks/{taskId}/track`：任务轨迹
- `GET /api/tasks/{taskId}/history`：历史数据
- `POST /api/tasks/{taskId}/cancel`：任务取消
- `POST /api/tasks/{taskId}/retry`：任务重试

### 7.3 状态管理
- 列表状态：`filters` `pagination`
- 数据状态：`tasks` `taskDetail` `track` `history`
- UI 状态：`loading` `error` `drawerOpen`

### 7.4 组件拆分
- `TaskListTable`：任务列表与筛选
- `TaskDetailPanel`：任务详情
- `TaskTrackPanel`：轨迹与回放
- `TaskHistoryPanel`：历史数据与告警记录

### 7.5 交互流程
- 计划生成任务 → 进入任务列表
- 任务详情 → 查看轨迹/历史数据
- 任务取消/重试 → 更新状态与日志
- 跳转监控 → 打开实时监控页面

### 7.6 异常处理
- 任务已执行不可删除
- 取消失败：提示原因并刷新状态
- 轨迹缺失：提示无轨迹数据

### 7.7 验收要点
- 任务列表与计划关联可追溯
- 轨迹与历史数据可查看
- 取消/重试状态准确

## 8. 资源/媒体库管理

### 8.1 模块拆解
- 媒体资源管理：资源统计、分类与标签
- 资源列表：图片/视频/报告统一列表
- 资源预览（图片）：缩略图、放大、基础信息
- 资源预览（视频）：播放器、时长、码率

### 8.2 接口清单
- `GET /api/media?type=&keyword=&page=`：资源列表
- `GET /api/media/{mediaId}`：资源详情
- `POST /api/media`：上传/入库
- `DELETE /api/media/{mediaId}`：删除资源
- `GET /api/media/{mediaId}/preview`：预览地址
- `GET /api/media/stats`：资源统计

### 8.3 状态管理
- 列表状态：`filters` `pagination`
- 数据状态：`mediaList` `mediaDetail` `stats`
- UI 状态：`loading` `error` `previewOpen`

### 8.4 组件拆分
- `MediaStatsCards`：资源统计
- `MediaListTable`：资源列表与筛选
- `MediaPreviewModal`：图片/视频预览
- `MediaUploadDialog`：上传与入库

### 8.5 交互流程
- 筛选资源 → 拉取列表 → 查看详情/预览
- 上传资源 → 校验 → 入库 → 刷新列表
- 删除资源 → 二次确认 → 更新列表

### 8.6 异常处理
- 预览失败：提示重试或下载原文件
- 上传失败：保留记录并提示原因
- 删除受限：资源被关联任务时禁止删除

### 8.7 验收要点
- 列表筛选与统计一致
- 预览可用且信息完整
- 上传/删除操作可追溯

## 9. 客户管理

### 9.1 模块拆解
- 客户信息管理：客户档案、联系人、状态
- 客户需求管理：需求列表、优先级、进度

### 9.2 接口清单
- `GET /api/customers?status=&keyword=&page=`：客户列表
- `POST /api/customers`：新增客户
- `GET /api/customers/{customerId}`：客户详情
- `PUT /api/customers/{customerId}`：更新客户
- `DELETE /api/customers/{customerId}`：删除客户
- `GET /api/customer-requests?status=&customerId=&page=`：需求列表
- `POST /api/customer-requests`：新增需求
- `PUT /api/customer-requests/{requestId}`：更新需求

### 9.3 状态管理
- 列表状态：`filters` `pagination`
- 数据状态：`customers` `customerDetail` `requests`
- UI 状态：`loading` `error` `drawerOpen`

### 9.4 组件拆分
- `CustomerListTable`：客户列表与筛选
- `CustomerDetailPanel`：客户详情与联系人
- `RequestListTable`：需求列表与状态

### 9.5 交互流程
- 新增客户 → 校验 → 保存 → 进入客户列表
- 新增需求 → 关联客户 → 保存 → 进入需求列表

### 9.6 异常处理
- 客户名重复：提示并阻止提交
- 删除受限：存在需求时禁止删除客户

### 9.7 验收要点
- 客户与需求关联准确
- 列表筛选生效

## 10. 系统管理

### 10.1 模块拆解
- 组织管理：组织结构、成员归属
- 项目管理：项目列表、新增、编辑
- 用户管理：用户列表、启用/禁用
- 角色管理：角色权限配置
- 操作日志：操作记录查询
- 登录日志：登录记录查询

### 10.2 接口清单
- `GET /api/orgs?keyword=&page=`：组织列表
- `POST /api/orgs`：新增组织
- `PUT /api/orgs/{orgId}`：更新组织
- `DELETE /api/orgs/{orgId}`：删除组织
- `GET /api/projects?keyword=&page=`：项目列表
- `POST /api/projects`：新增项目
- `PUT /api/projects/{projectId}`：更新项目
- `DELETE /api/projects/{projectId}`：删除项目
- `GET /api/users?status=&keyword=&page=`：用户列表
- `POST /api/users`：新增用户
- `PUT /api/users/{userId}`：更新用户
- `POST /api/users/{userId}/disable`：禁用用户
- `GET /api/roles?keyword=&page=`：角色列表
- `POST /api/roles`：新增角色
- `PUT /api/roles/{roleId}`：更新角色
- `GET /api/logs/ops?userId=&page=`：操作日志
- `GET /api/logs/login?userId=&page=`：登录日志

### 10.3 状态管理
- 列表状态：`filters` `pagination`
- 数据状态：`orgs` `projects` `users` `roles` `logs`
- UI 状态：`loading` `error` `dialogOpen`

### 10.4 组件拆分
- `OrgListTable`：组织列表
- `ProjectListTable`：项目列表与编辑
- `UserListTable`：用户列表与启用/禁用
- `RoleListTable`：角色列表与权限
- `OpLogTable`：操作日志
- `LoginLogTable`：登录日志

### 10.5 交互流程
- 新增/编辑 → 校验 → 保存 → 列表刷新
- 禁用用户 → 二次确认 → 状态更新
- 角色权限 → 保存 → 角色生效

### 10.6 异常处理
- 权限不足：隐藏操作入口
- 删除受限：存在成员/项目时禁止删除组织
- 角色冲突：权限重叠提示

### 10.7 验收要点
- 权限配置生效
- 日志查询可用
- 用户禁用立即生效

## 11. 个人中心

### 11.1 模块拆解
- 我的消息：消息列表与已读状态
- 消息查看：消息详情
- 个人信息：基础信息维护
- 修改密码：密码校验与更新

### 11.2 接口清单
- `GET /api/messages?status=&page=`：消息列表
- `GET /api/messages/{messageId}`：消息详情
- `POST /api/messages/{messageId}/read`：标记已读
- `GET /api/profile`：个人信息
- `PUT /api/profile`：更新个人信息
- `POST /api/profile/password`：修改密码

### 11.3 状态管理
- 列表状态：`filters` `pagination`
- 数据状态：`messages` `messageDetail` `profile`
- UI 状态：`loading` `error` `drawerOpen`

### 11.4 组件拆分
- `MessageListTable`：消息列表与筛选
- `MessageDetailPanel`：消息详情
- `ProfileForm`：个人信息
- `PasswordForm`：修改密码

### 11.5 交互流程
- 消息列表 → 查看详情 → 标记已读
- 更新个人信息 → 保存 → 提示成功
- 修改密码 → 校验 → 更新成功并重新登录

### 11.6 异常处理
- 消息已删除：提示不可查看
- 密码校验失败：提示原因并重试

### 11.7 验收要点
- 已读状态准确
- 个人信息更新生效
- 密码修改后需重新登录

## 12. 算法管理

### 12.1 模块拆解
- 算法列表：名称、版本、状态、来源
- 算法详情：模型信息、输入输出、性能指标
- 算法启停：上线/下线与灰度控制
- 算法配置：阈值/参数配置

### 12.2 接口清单
- `GET /api/algorithms?status=&keyword=&page=`：算法列表
- `POST /api/algorithms`：新增算法
- `GET /api/algorithms/{algoId}`：算法详情
- `PUT /api/algorithms/{algoId}`：更新算法
- `POST /api/algorithms/{algoId}/enable`：启用算法
- `POST /api/algorithms/{algoId}/disable`：停用算法
- `PUT /api/algorithms/{algoId}/config`：更新算法配置

### 12.3 状态管理
- 列表状态：`filters` `pagination`
- 数据状态：`algorithms` `algoDetail` `algoConfig`
- UI 状态：`loading` `error` `dialogOpen`

### 12.4 组件拆分
- `AlgorithmListTable`：算法列表与筛选
- `AlgorithmDetailPanel`：算法详情
- `AlgorithmConfigForm`：算法配置
- `AlgorithmStatusToggle`：启停操作

### 12.5 交互流程
- 新增/编辑算法 → 校验 → 保存
- 启停算法 → 二次确认 → 状态更新
- 修改配置 → 保存 → 生效提示

### 12.6 异常处理
- 启停失败：提示原因并回滚状态
- 配置不合法：阻止提交并提示

### 12.7 验收要点
- 启停与状态一致
- 配置修改生效

## 13. 登录/系统界面

### 13.1 模块拆解
- 登录界面：账号密码/验证码登录
- 作品介绍：系统简介与版本信息
- 系统界面：主框架导航与基础布局

### 13.2 接口清单
- `POST /api/auth/login`：登录
- `POST /api/auth/logout`：退出
- `GET /api/auth/me`：当前用户信息
- `GET /api/system/version`：系统版本信息

### 13.2.1 字段补充（建议）
- 登录请求：`username` `password` `captcha`（可选）
- 登录响应：`token` `tokenExpireAt` `user` `permissions`
- 作品介绍：`productName` `version` `description` `updatedAt`

### 13.3 状态管理
- 登录状态：`token`（Sa-Token）`user` `permissions`
- UI 状态：`loading` `error`

### 13.4 组件拆分
- `LoginForm`：登录表单
- `IntroPanel`：作品介绍
- `AppShell`：系统主框架

### 13.5 交互流程
- 登录 → 获取用户信息 → 进入主框架
- 退出 → 清理状态 → 返回登录

### 13.6 异常处理
- 登录失败：提示错误原因
- 权限异常：跳转无权限页

### 13.7 验收要点
- 登录流程可用
- 退出清理生效
