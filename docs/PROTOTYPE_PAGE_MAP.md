# 原型页面映射（mkdbbrow）

> 来源：`mkdbbrow/extra/data.1.js` 解码得到的原型页面名称（44 页）。
> 目的：建立原型页与实际路由/组件的对应关系，便于逐页对齐还原。

| 原型页面 | 路由 | 组件 | 状态 | 备注 |
| --- | --- | --- | --- | --- |
| 作品介绍 | - | - | 待对齐 | 原型封面/介绍页 |
| 登录界面 | /login | frontend/src/views/Login.vue | 大致对齐 | - |
| 首页 | / | frontend/src/views/Dashboard.vue | 大致对齐 | - |
| 数据统计 | /statistics | frontend/src/views/Statistics.vue | 大致对齐 | 原型独立页面 |
| 飞行器管理 | /devices | frontend/src/views/Devices.vue | 大致对齐 | - |
| 机场管理 | /devices | frontend/src/views/Devices.vue | 待对齐 | 可能为设备子模块 |
| 设备厂商管理 | /system | frontend/src/views/SystemManagement.vue | 待对齐 | 可能为系统配置子模块 |
| 关联设备 | /devices | frontend/src/views/Devices.vue | 待对齐 | 可能为设备绑定子模块 |
| 飞手管理 | /personnel | frontend/src/views/Personnel.vue | 待对齐 | - |
| 航线管理 | - | - | 待对齐 | 当前未实现 |
| 新增航线 | - | - | 待对齐 | 当前未实现 |
| 航线预演 | /routes/preview | frontend/src/views/RoutePreview.vue | 待对齐 | - |
| 航线详情 | - | - | 待对齐 | 当前未实现 |
| 计划管理 | /plans | frontend/src/views/Plans.vue | 待对齐 | - |
| 待审核计划 | /plans | frontend/src/views/Plans.vue | 待对齐 | 计划列表中的筛选/Tab |
| 任务管理 | /tasks | frontend/src/views/Tasks.vue | 待对齐 | - |
| 任务轨迹 | /tasks/:id | frontend/src/views/TaskMonitor.vue | 待对齐 | 任务监控页子区块 |
| 任务查看（飞行任务） | /tasks/:id | frontend/src/views/TaskMonitor.vue | 待对齐 | 任务详情 |
| 任务监控（四宫格） | /tasks/:id | frontend/src/views/TaskMonitor.vue | 待对齐 | 监控布局切换 |
| 任务监控（九宫格） | /tasks/:id | frontend/src/views/TaskMonitor.vue | 待对齐 | 监控布局切换 |
| 飞行控制（虚拟座舱） | /tasks/:id | frontend/src/views/TaskMonitor.vue | 待对齐 | 控制面板区块 |
| 历史数据 | - | - | 待对齐 | 当前未实现 |
| 人员查看 | /personnel | frontend/src/views/Personnel.vue | 待对齐 | 详情态 |
| 设备查看 | /devices | frontend/src/views/Devices.vue | 待对齐 | 详情态 |
| 算法管理 | /algorithms | frontend/src/views/AlgorithmManagement.vue | 待对齐 | - |
| 媒体资源管理 | /media | frontend/src/views/MediaLibrary.vue | 待对齐 | - |
| 资源列表 | /media | frontend/src/views/MediaLibrary.vue | 待对齐 | 列表视图 |
| 资源预览（图片） | /media | frontend/src/views/MediaLibrary.vue | 待对齐 | 预览弹层 |
| 资源预览（视频） | /media | frontend/src/views/MediaLibrary.vue | 待对齐 | 预览弹层 |
| 客户信息管理 | /customers | frontend/src/views/CustomerManagement.vue | 待对齐 | - |
| 客户需求管理 | /customers | frontend/src/views/CustomerManagement.vue | 待对齐 | Tab/子模块 |
| 组织管理 | /system | frontend/src/views/SystemManagement.vue | 待对齐 | Tab/子模块 |
| 项目管理 | /system | frontend/src/views/SystemManagement.vue | 待对齐 | Tab/子模块 |
| 新增项目 | /system | frontend/src/views/SystemManagement.vue | 待对齐 | 弹窗 |
| 编辑项目 | /system | frontend/src/views/SystemManagement.vue | 待对齐 | 弹窗 |
| 用户管理 | /system | frontend/src/views/SystemManagement.vue | 待对齐 | Tab/子模块 |
| 角色管理 | /system | frontend/src/views/SystemManagement.vue | 待对齐 | Tab/子模块 |
| 我的消息 | /profile | frontend/src/views/ProfileCenter.vue | 待对齐 | 消息列表 |
| 消息查看 | /profile | frontend/src/views/ProfileCenter.vue | 待对齐 | 详情弹层 |
| 个人信息 | /profile | frontend/src/views/ProfileCenter.vue | 待对齐 | 个人信息卡片 |
| 修改密码 | /profile | frontend/src/views/ProfileCenter.vue | 待对齐 | 修改密码表单 |
| 操作日志 | /system | frontend/src/views/SystemManagement.vue | 待对齐 | 日志列表 |
| 登录日志 | /system | frontend/src/views/SystemManagement.vue | 待对齐 | 日志列表 |
| 详情 | - | - | 待对齐 | 原型通用详情页，需确认入口 |
