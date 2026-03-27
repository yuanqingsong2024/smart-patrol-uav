# 前后端开发任务清单（阶段版）

> 说明：本清单用于开发阶段任务拆解与跟踪，默认状态为未完成。  
> 更新时间：2026-01-27

## 0. 基础设施与通用能力

### 前端
- [x] 初始化项目结构与基础布局（AppShell）
- [x] 路由与权限守卫（登录/无权限/白名单）
- [x] API Client（axios 实例、错误处理、拦截器）
- [x] WebSocket Client（重连、心跳、事件分发）
- [x] 全局状态（用户/权限/项目/组织）
- [x] 统一空态/加载/错误组件

### 后端
- [x] 认证鉴权（Sa-Token 登录/校验/权限）
- [x] 统一响应与错误码（ApiResponse + ERROR_*）
- [x] WebSocket 网关（遥测/告警/AI）
  - [x] 连接鉴权与多租户隔离
  - [x] 主题路由与订阅管理
  - [x] 断线重连与消息补偿
  - [x] 背压/限流与消息丢弃策略
- [x] 日志与审计（操作/登录）
  - [x] 操作日志结构与字段字典
  - [x] 登录审计与异常登录告警
  - [x] 日志保留策略与脱敏
- [x] 存储与中间件集成（PostgreSQL/Redis/Kafka/MinIO）
- [x] 数据库建表/迁移与版本管理
  - [x] Redis 缓存策略与失效规则
  - [x] Kafka Topic 规划与消息格式
  - [x] MinIO 桶策略与生命周期

### DJI Cloud API（基础接入）
- [x] 开发者平台注册与 Cloud API 应用创建/激活（license 邮件）
- [x] 开发者平台账号/应用配置与密钥管理
- [x] 公网域名与 HTTPS 回调可达（证书/防火墙/白名单）
- [x] 应用信息配置（appId/appKey/appSecret/回调地址）
- [x] Access Token 获取与刷新机制（过期处理）
  - [x] Token 缓存与并发刷新锁
  - [x] 时钟偏差处理与过期预刷新
- [x] 应用凭据安全存储与配置下发（appId/appKey/appLicense）
- [x] Cloud Adapter 服务骨架（HTTP + MQTT 客户端）
- [x] MQTT 连接配置与重连策略（SSL/QoS/心跳）
- [x] 回调/推送验签与安全策略（白名单、密钥轮换、幂等）
  - [x] 时间戳/随机数校验与防重放
  - [x] 幂等键设计与回放保护
- [x] 主题订阅与消息解析（设备/任务/遥测/告警）
- [x] 统一消息模型与错误码映射（重试/告警）
  - [x] DJI 错误码映射到平台 ERROR_*（docs\\cn\\71.error-code.md）
  - [x] 错误分级与重试/告警策略
- [x] 联调与模拟环境（沙箱/测试设备）
- [x] 参考 DJI Cloud API Demo 技术栈与版本对齐评估（与现有选型差异）
- [x] 前端配置项清单与环境化（baseURL/websocketURL/amapKey/rtmp）
- [x] 后端配置项清单与环境化（mysql/mqtt/redis/对象存储）
- [x] 数据库初始化脚本对照与迁移（cloud_sample.sql）
- [x] MQTT 认证策略与账号初始化（匿名/用户名密码）
- [x] Pilot 2 登录接入联调（pilot-login）
- [x] Web 端默认账号/权限初始化（adminPC）
- [x] Docker 部署对照（镜像加载/脚本构建/compose 启动）
- [x] 文档索引与版本锁定（docs\\cn\\00.index.md）
- [x] 文档阅读地图与能力边界确认（docs\\cn\\01.tutorial-map.md）
- [x] 飞行安全与合规提示纳入设计说明（docs\\cn\\02.flight-safety-notification.md）
- [x] 调试与排错清单（docs\\cn\\50.debug\\*、docs\\cn\\71.error-code.md、docs\\cn\\80.faq.md）
  - [x] Pilot2 WebView 调试（10.dji-pilot2-webview-debug.md）
  - [x] 日志导出与问题定位（20.log-export.md）
  - [x] MQTTX 订阅调试（30.mqttx.md）
- [x] MQTT Topic 定义对接与权限规划（docs\\cn\\60.api-reference\\10.pilot-to-cloud\\00.mqtt\\00.topic-definition.md、docs\\cn\\60.api-reference\\20.dock-to-cloud\\00.mqtt\\00.topic-definition.md）
  - [x] Topic 命名与环境隔离（dev/staging/prod）
  - [x] MQTT ACL 权限与 pub/sub 规则
  - [x] QoS/retain/clean session 策略
  - [x] 连接生命周期与会话保持策略
- [x] Pilot JSBridge 接入梳理（docs\\cn\\30.feature-set\\10.pilot-feature-set\\10.pilot-access-to-cloud.md）
  - [x] License 认证与模块加载流程
  - [x] 获取 Token 与设置工作空间 ID
  - [x] 设置平台名称与 WebView 入口
  - [x] 加载态势感知/地图元素/媒体/航线/直播模块
- [x] 物模型/属性事件模型对齐（docs\\cn\\10.overview\\40.basic-concept\\30.thing-model.md）
- [x] 环境准备清单（参考 DJI Demo）
  - [x] Linux 云服务器（Ubuntu 16.04）
  - [x] Java openJDK 17
  - [x] MySQL 8.0.26 / EMQX 4.4.0 / Redis 6.2
  - [x] Nginx 1.20.2
  - [x] Vue 3.0.5 / Node.js 17.8
  - [x] 前端知识准备：TS/HTML/CSS、Vue3、Ant Design Vue v2、HTTP/WebSocket、Nginx、 高德地图 API
  - [x] 后端知识准备：Java、Spring Boot、MQTT、MySQL、WebSocket、Redis
- [x] 功能对照（官方演示视频）
  - [x] Pilot 上云
  - [x] 机场上云
  - [x] 直播功能
  - [x] 地图元素
  - [x] 媒体管理
  - [x] Pilot 航线管理
  - [x] 固件升级
  - [x] 远程日志
  - [x] HMS 功能

## 0.1 MVP 前后端流程闭环（最小系统）

### MVP 目标流程
- [x] 登录 → 设备列表 → 计划创建 → 任务生成 → 任务监控（状态 + 简易遥测）

### MVP 页面清单（前端）
- [x] 登录页（账号/密码/错误提示）
- [x] 设备列表页（基础状态）
- [x] 计划列表/创建页（基础字段）
- [x] 任务列表页（状态/筛选）
- [x] 任务监控页（状态、简易遥测、日志流）

### MVP 接口清单（后端）
- [x] 认证
  - [x] POST /api/auth/login
  - [x] POST /api/auth/logout
  - [x] GET /api/auth/me
- [x] 设备
  - [x] GET /api/devices
  - [x] GET /api/devices/{id}
  - [x] POST /api/devices（可选：初期用模拟/导入）
- [x] 计划
  - [x] GET /api/plans
  - [x] POST /api/plans
  - [x] GET /api/plans/{id}
  - [x] POST /api/plans/{id}/submit
  - [x] POST /api/plans/{id}/approve
- [x] 任务
  - [x] GET /api/tasks
  - [x] GET /api/tasks/{id}
  - [x] POST /api/tasks/{id}/start
  - [x] POST /api/tasks/{id}/cancel
  - [x] POST /api/tasks/{id}/complete
- [x] 监控/遥测
  - [x] GET /api/tasks/{id}/telemetry/latest
  - [x] GET /api/tasks/{id}/telemetry/track（可选）
  - [x] WS /ws/tasks（状态/遥测推送）

### MVP 数据模型（最小集）
- [x] user（登录与权限）
- [x] device（设备基础信息与状态）
- [x] plan（计划基础字段与状态）
- [x] task（任务与执行状态）
- [x] telemetry（简易遥测/位置/电量）

## 1. 首页大屏

### 前端
- [x] 筛选条（项目/区域/时间/刷新）
- [x] KPI 指标卡
- [x] 地图面板（点位/图层/联动）
- [x] 任务概览、设备概览
- [x] 告警流、趋势图

### 后端
- [x] 总览指标聚合接口
  - [x] 指标计算口径与缓存策略
- [x] 地图数据接口
  - [x] 图层/点位数据分级加载
- [x] 趋势数据接口
  - [x] 时间窗口与降采样策略
- [x] 告警与状态 ws 推送
  - [x] 告警分级与推送频率控制
- [x] 态势感知与地图元素 API 对接（docs\\cn\\30.feature-set\\10.pilot-feature-set\\20.pilot-situation-awareness.md）
  - [x] 设备拓扑列表获取（10.obtain-device-topology-list.md）
  - [x] 拓扑字段映射与状态标准化
  - [x] 组织/项目/设备范围过滤
  - [x] 拓扑列表分页/缓存策略
  - [x] 设备拓扑/状态 WS 消息推送（docs\\cn\\60.api-reference\\10.pilot-to-cloud\\20.websocket\\20.situation-awareness\\10.message-push.md）
  - [x] WS 消息类型与事件路由
  - [x] 推送频率控制与合并策略
- [x] 地图元素 HTTPS/WS 消息对接（docs\\cn\\60.api-reference\\10.pilot-to-cloud\\10.https\\10.map-elements\\*、docs\\cn\\60.api-reference\\10.pilot-to-cloud\\20.websocket\\10.map-elements\\*）
  - [x] 创建地图元素（10.create.md）
  - [x] 创建请求校验与元素类型映射
  - [x] 坐标/几何合法性校验
  - [x] 工作空间权限与可见性规则
  - [x] 更新地图元素（20.update.md）
  - [x] 乐观锁/版本控制
  - [x] 部分更新与字段白名单
  - [x] 获取地图元素（30.obtain.md）
  - [x] 分页/筛选与范围查询
  - [x] 图层/标签/类型过滤
  - [x] 删除地图元素（40.delete.md）
  - [x] 删除幂等与级联处理
  - [x] 软删除与恢复策略
  - [x] 地图元素 WS 消息推送（10.message-push.md）
  - [x] 推送订阅与增量更新策略
  - [x] 订阅鉴权与断线重连补偿

## 2. 任务监控/虚拟座舱

### 前端
- [x] 任务头部与状态展示
- [x] 视频布局（四宫格/九宫格）
- [x] 遥测面板 + 轨迹地图
- [x] 指令控制（暂停/继续/返航/降落）
- [x] 告警处置与回放时间轴
- [x] AI 识别结果面板
- [x] 云台/相机控制、喊话器、实时语音
- [x] 机场/无人机直播画面

### 后端
- [x] 任务详情与状态查询

## 9. 原型对齐还原（mkdbbrow）

> 目标：前端页面视觉与布局与 `mkdbbrow/` 中墨刀原型一致；输出页面映射与对齐进度。

### 9.1 资源与映射
- [x] 解码原型数据并生成页面清单（44 个页面）
- [x] 建立页面映射表（原型页 -> 路由 -> 组件）（docs/PROTOTYPE_PAGE_MAP.md）
- [x] 提取基础样式基线（字体/字号/颜色/阴影/圆角/间距）并固化为 CSS 变量

### 9.2 通用布局与组件
- [x] 全局布局（侧边栏/顶部栏/面包屑/内容区）与原型一致
- [x] 表格/筛选条/分页/按钮/标签/卡片样式对齐
- [x] 表单输入（输入框/选择器/日期/开关）样式对齐
- [x] 空态/加载/错误态与原型一致

### 9.3 页面逐一还原（按原型清单）
- [x] 登录界面（大致）
- [x] 首页（大致）
- [x] 数据统计（大致）
- [x] 飞行器管理（大致）
- [x] 机场管理
- [x] 设备厂商管理
- [x] 关联设备
- [x] 飞手管理
- [x] 航线管理
- [x] 新增航线
- [x] 航线预演
- [x] 航线详情
- [x] 计划管理
- [x] 待审核计划
- [x] 任务管理
- [x] 任务轨迹
- [x] 任务查看（飞行任务）
- [x] 任务监控（四宫格）
- [x] 任务监控（九宫格）
- [x] 飞行控制（虚拟座舱）
- [x] 历史数据
- [x] 人员查看
- [x] 设备查看
- [x] 算法管理
- [x] 媒体资源管理
- [x] 资源列表
- [x] 资源预览（图片）
- [x] 资源预览（视频）
- [x] 客户信息管理
- [x] 客户需求管理
- [x] 组织管理
- [x] 项目管理
- [x] 新增项目
- [x] 编辑项目
- [x] 用户管理
- [x] 角色管理
- [x] 我的消息
- [x] 消息查看
- [x] 个人信息
- [x] 修改密码
- [x] 操作日志
- [x] 登录日志
- [x] 详情
  - [x] 状态汇总与进度百分比计算
- [x] 遥测 ws 推送 + 轮询备用
  - [x] 遥测写入与回放存储
- [x] 视频流信息与延迟统计
  - [x] 播放器心跳与卡顿统计
- [x] 控制指令下发与回执
  - [x] 指令轨迹与审计日志
- [x] AI 识别事件推送
  - [x] 识别结果去重与合并
- [x] 直播画面接口（airport/uav）
  - [x] 直播鉴权与播放地址签名
- [x] DJI Cloud API 遥测字段映射与单位标准化
  - [x] 遥测字段字典与单位换算表
  - [x] 时间戳来源与时钟同步策略
- [x] DJI Cloud API 控制指令适配（暂停/继续/返航/降落/云台/相机）
  - [x] 指令能力校验与权限控制
  - [x] 指令限频与安全边界
  - [x] 指令回执超时与失败重试
  - [x] 指令全链路监控指标（延迟/成功率/失败率）
  - [x] 指令重试与超时统计报表
  - [x] 关键指令 SLO 告警阈值
- [x] DJI Cloud API 任务状态回传与平台状态机映射
  - [x] 状态码/阶段映射与异常状态处理
  - [x] 回执/确认消息对接
- [x] Dock/Pilot 直播与 DRC/远控协议对接（docs\\cn\\30.feature-set\\10.pilot-feature-set\\30.pilot-livestream.md、docs\\cn\\30.feature-set\\20.dock-feature-set\\30.dock-livestream.md、docs\\cn\\30.feature-set\\20.dock-feature-set\\100.drc.md）
  - [x] Pilot 直播能力/开停/清晰度（docs\\cn\\60.api-reference\\10.pilot-to-cloud\\00.mqtt\\20.rc-pro\\20.live.md）
  - [x] 其他遥控器直播能力（docs\\cn\\60.api-reference\\10.pilot-to-cloud\\00.mqtt\\30.others\\20.rc\\20.live.md）
  - [x] 直播协议适配（RTMP/RTSP/WebRTC/GB28181）
  - [x] 直播协议优先级与降级策略
  - [x] Dock 直播能力/开停/清晰度/镜头（docs\\cn\\60.api-reference\\20.dock-to-cloud\\00.mqtt\\20.dock\\00.dock1\\30.live.md、10.dock2\\30.live.md）
  - [x] 直播链路鉴权与过期策略
  - [x] 码流源切换与多码流策略
  - [x] 码流参数配置（分辨率/码率/帧率）
  - [x] 直播延迟监测与告警阈值
  - [x] 直播链路恢复与重连策略
  - [x] DRC 指令与心跳（docs\\cn\\60.api-reference\\20.dock-to-cloud\\00.mqtt\\20.dock\\00.dock1\\110.drc.md、10.dock2\\110.drc.md、10.pilot-to-cloud\\00.mqtt\\20.rc-pro\\30.drc.md）
  - [x] DRC 心跳超时与断线保护
  - [x] DRC 指令频控与安全限幅
  - [x] DRC 会话建立/释放与冲突检测
  - [x] DRC 指令序列号与回执关联
  - [x] DRC 预检查（设备在线/RTK/安全状态）
  - [x] DRC 控制模式切换与互斥策略
  - [x] DRC 紧急停止/降落指令优先级
  - [x] DRC 云台/负载控制能力映射
  - [x] 远程控制指令（docs\\cn\\60.api-reference\\10.pilot-to-cloud\\00.mqtt\\20.rc-pro\\40.remote-control.md、20.dock\\10.dock2\\180.remote-control.md）
  - [x] 远控指令回执与异常回退
  - [x] 远控权限与并发控制（单控/抢占）
  - [x] 远控指令安全边界与黑名单
  - [x] 远控参数映射（航向/高度/速度/云台）
  - [x] 远控与任务态互斥/切换策略

## 3. 航线预演

### 前端
- [x] 航点列表与高亮
- [x] 预演地图与控制条
- [x] 风险/结果汇总与报告导出

### 后端
- [x] 航线与航点数据接口
  - [x] 航点高度/速度/动作校验
- [x] 规则校验与风险评估
  - [x] 风险项枚举与评分模型
- [x] 预演结果缓存
  - [x] 预演结果版本与过期策略
- [x] 报告生成
  - [x] 报告模板与导出格式
- [x] DJI WPML 解析与校验（docs\\cn\\60.api-reference\\00.dji-wpml\\*）
  - [x] WPML 概览与基础约束（10.overview.md）
  - [x] 坐标系/高程基准校验
  - [x] 航线模板 KML 解析（20.template-kml.md）
  - [x] 模板字段缺失/默认值策略
  - [x] 航线 WPML 解析（30.waylines-wpml.md）
  - [x] 航点参数合法性与限值校验
  - [x] 通用元素解析（40.common-element.md）
  - [x] 动作序列与负载能力匹配

## 4. 设备管理

### 前端
- [x] 设备/机场/厂商列表
- [x] 绑定/解绑弹窗
- [x] 维护计划与记录
- [x] 异常反馈

### 后端
- [x] 设备 CRUD
- [x] 设备状态同步（在线/电量/健康）
- [x] 机场与厂商 CRUD
- [x] 绑定关系与冲突校验
- [x] 维护计划/记录
- [x] 异常反馈
  - [x] DJI Cloud API 设备注册与绑定（Dock/无人机/负载）
  - [x] 设备能力/型号映射与校验
- [x] 设备心跳/在线状态映射与告警触发
- [x] 设备/机场属性 MQTT 协议对接（docs\\cn\\60.api-reference\\20.dock-to-cloud\\00.mqtt\\20.dock\\00.dock1\\00.properties.md、docs\\cn\\60.api-reference\\20.dock-to-cloud\\00.mqtt\\20.dock\\10.dock2\\00.properties.md）
  - [x] Dock1 属性上报/设置（00.properties.md）
  - [x] Dock2 属性上报/设置（00.properties.md）
  - [x] 属性变更事件入库与审计
  - [x] 属性下发回执与失败重试
- [x] 设备组织/绑定关系对接（docs\\cn\\60.api-reference\\20.dock-to-cloud\\00.mqtt\\20.dock\\00.dock1\\20.organization.md、docs\\cn\\60.api-reference\\20.dock-to-cloud\\00.mqtt\\20.dock\\10.dock2\\20.organization.md）
  - [x] 设备绑定查询与组织绑定（20.organization.md）
  - [x] 绑定码生成与过期策略
  - [x] 飞行器属性对接（docs\\cn\\60.api-reference\\20.dock-to-cloud\\00.mqtt\\10.aircraft\\*）
  - [x] M30 飞行器属性（00.m30-properties.md）
  - [x] M3D 飞行器属性（10.m3d-properties.md）
  - [x] 飞行器属性与业务字段映射表
- [x] Pilot 侧设备/遥控器属性 MQTT 对接（docs\\cn\\60.api-reference\\10.pilot-to-cloud\\00.mqtt\\*）
  - [x] M3 系列属性上报（10.m3-series\\00.properties.md）
  - [x] 其他机型属性上报（30.others\\10.aircraft\\00.properties.md）
  - [x] RC Pro 属性与设备信息（20.rc-pro\\00.properties.md、20.rc-pro\\10.device.md）
  - [x] 其他遥控器属性与设备信息（30.others\\20.rc\\00.properties.md、30.others\\20.rc\\10.device.md）
  - [x] Dock 设备功能指令对接（dock1/dock2）
  - [x] 设备信息查询（10.device.md）
  - [x] 设备信息与资产台账同步
  - [x] 配置更新/NTP（100.config.md）
  - [x] NTP 不可达兜底策略
  - [x] 指令下发与回执（70.cmd.md）
  - [x] 指令队列与并发控制
  - [x] 指令参数校验与默认值策略
  - [x] 指令幂等与重复请求抑制
  - [x] 指令执行前置条件检查
  - [x] 指令失败原因解析与归档
  - [x] 指令回执超时与超时补偿
  - [x] 指令执行耗时与SLA监控
  - [x] 飞行安全/禁飞区（170.flysafe.md）
  - [x] 禁飞区规则与告警联动
  - [x] 飞行安全配置变更审计
  - [x] 安全配置下发回执与生效确认
  - [x] 禁飞区数据版本与覆盖优先级
  - [x] 安全配置与任务前置校验联动
  - [x] 远程解禁与授权流程
  - [x] AirSense 目标探测（120.airsense.md）
  - [x] 目标探测事件入库与推送
  - [x] 目标探测去重与阈值策略
  - [x] 自定义飞行区（130.custom-flight-area.md）
  - [x] 飞行区文件校验与版本管理
  - [x] 飞行区发布/回滚与生效确认
  - [x] 飞行区范围查询与可视化同步
  - [x] 飞行区与任务规划冲突检测
  - [x] PSDK/ESDK 互联互通（140.psdk.md、150.psdk-transmit-custom-data.md、160.esdk-transmit-custom-data.md）
  - [x] 自定义数据通道解析与路由
  - [x] 自定义数据签名/鉴权与限流
  - [x] PSDK 数据协议版本兼容
  - [x] 自定义数据 Schema 校验
  - [x] 自定义数据落库与检索策略
    - [x] 数据通道与业务事件映射
  - [x] HMS 告警对接（60.hms.md）
  - [x] HMS 告警文案/级别映射（hms.json）
  - [x] HMS 去重/抑制与告警闭环
  - [x] HMS 告警分级与升级策略
  - [x] 告警确认/处置/关闭流程
  - [x] 告警聚合与关联分析（设备/任务/时间）
  - [x] 远程调试/任务调试（70.remote-debug.md）
  - [x] 调试命令审计与权限控制
  - [x] 调试命令超时与回滚策略
  - [x] 固件升级（80.firmware.md）
  - [x] 升级任务创建/进度/失败回滚
  - [x] 升级包来源校验与校验和验证
  - [x] 升级前置条件检查（电量/网络/温度）
  - [x] 升级窗口与任务避让策略
  - [x] 升级失败重试与禁回滚规则
  - [x] 远程日志（90.log.md）
  - [x] 日志上传进度/中断恢复
  - [x] 日志权限与敏感信息脱敏
  - [x] 日志文件索引与生命周期管理
  - [x] 日志下载鉴权与审计
- [x] 多机场协同能力（docs\\cn\\30.feature-set\\20.dock-feature-set\\120.multi-dock.md）
  - [x] 多机场任务调度与资源占用策略
  - [x] 多机场状态汇聚与告警联动

## 5. 人员设备

### 前端
- [x] 飞手列表/详情
- [x] 分配与证照状态
- [x] 飞行履历与统计

### 后端
-- [x] 飞手 CRUD 与证照校验
  - [x] 证照有效期提醒与过期处理
-- [x] 分配冲突检测
  - [x] 设备/任务冲突规则
-- [x] 飞行履历与统计接口
  - [x] 飞行时长与任务统计口径

## 6. 计划管理

### 前端
- [x] 列表/详情/审核
- [x] 排程编辑与冲突提示

### 后端
- [x] 计划 CRUD 与审核流
  - [x] 审核节点与回退规则
- [x] 排程规则解析
  - [x] 排程冲突优先级策略
- [x] 冲突检测与排程预览
  - [x] 预览结果与差异展示
- [x] 任务生成
  - [x] 任务批量生成与失败补偿
  - [x] DJI Cloud API 任务模型映射（航线/航点/参数）
    - [x] 航线版本兼容与模板升级策略
    - [x] 任务参数默认值与边界校验
  - [x] DJI Cloud API 任务下发与回执映射
  - [x] 任务失败/超时的重试与补偿策略
    - [x] 回执超时与任务取消策略
    - [x] 失败原因归档与重试白名单
  - [x] 任务下发/执行/取消协议对接（docs\\cn\\60.api-reference\\20.dock-to-cloud\\00.mqtt\\20.dock\\00.dock1\\50.wayline.md、docs\\cn\\60.api-reference\\20.dock-to-cloud\\00.mqtt\\20.dock\\10.dock2\\50.wayline.md）
    - [x] 下发任务/执行任务/取消任务
    - [x] 起飞前检查与安全校验参数
    - [x] 任务资源获取与航线文件关联
    - [x] 任务进度与状态上报处理
    - [x] 任务幂等与重复下发防护
    - [x] 任务状态与告警联动策略

## 7. 任务管理

### 前端
- [x] 列表/详情/轨迹/历史
- [x] 取消/重试/挂起/恢复/紧急标记

### 后端
- [x] 任务状态机与审计日志
  - [x] 状态迁移表与允许路径
  - [x] 异常状态恢复与手动干预
- [x] 轨迹与回放接口
  - [x] 轨迹采样与压缩策略
  - [x] 挂起/紧急任务处理
    - [x] 紧急策略与通知链路

## 8. 资源/媒体库

### 前端
- [x] 列表与筛选
- [x] 上传/预览/删除
- [x] 报告类资源预览

### 后端
- [x] 上传凭证/回调入库
  - [x] 回调验签与幂等处理
- [x] 预览签名 URL
  - [x] 签名过期与权限控制
- [x] 资源删除与校验
  - [x] 软删除与物理删除策略
- [x] DJI Cloud API 媒体流地址接入与索引
- [x] 直播/回放/截图/录制索引与鉴权
- [x] Pilot 媒体/航线文件管理 API 对接（docs\\cn\\60.api-reference\\10.pilot-to-cloud\\10.https\\30.media-management\\*、docs\\cn\\60.api-reference\\10.pilot-to-cloud\\10.https\\20.waypoint-management\\*）
  - [x] 媒体快传（10.fast-upload.md）
  - [x] 快传去重与文件指纹生成
  - [x] 已存在文件指纹获取（20.obtain-exited-tiny-fingerprint.md）
  - [x] 指纹索引存储与缓存策略
  - [x] 获取上传临时凭证（30.obtain-temporary-credential.md）
  - [x] 凭证过期/权限校验与续期
  - [x] 媒体上传结果上报（40.mediafile-upload-result-report.md）
  - [x] 结果回执与媒体状态同步
  - [x] 分组上传回调（50.group-upload-callback.md）
  - [x] 回调签名校验与幂等处理
  - [x] 航线文件列表获取（10.obtain-waypointfile-list.md）
  - [x] 列表分页/排序/过滤
  - [x] 航线文件临时凭证（20.obtain-temporary-credential.md）
  - [x] 航线文件凭证权限校验
  - [x] 航线文件下载地址（30.get-waypointfile-download-location.md）
  - [x] 下载链接有效期与访问控制
  - [x] 航线文件重名检查（40.get-duplicated-waypointfile-name.md）
  - [x] 命名规范与冲突策略
  - [x] 航线文件上传结果上报（50.waypointfile-upload-result-report.md）
  - [x] 上传结果与任务关联
  - [x] 批量收藏/取消收藏（60.collect-waypointfile-in-batch.md、70.cancel-collect.md）
  - [x] 收藏上限与幂等处理
  - [x] 文件完整性校验（hash/大小/时序）
  - [x] 对象存储路径与生命周期策略
- [x] Dock 媒体文件 MQTT 协议对接（docs\\cn\\60.api-reference\\20.dock-to-cloud\\00.mqtt\\20.dock\\00.dock1\\40.file.md、docs\\cn\\60.api-reference\\20.dock-to-cloud\\00.mqtt\\20.dock\\10.dock2\\40.file.md）
  - [x] 获取上传临时凭证与上传结果上报（40.file.md）
  - [x] 上传进度/完成消息处理
  - [x] 断点续传与失败重传策略

## 9. 客户管理

### 前端
- [x] 客户列表/详情
- [x] 需求管理

### 后端
- [x] 客户/需求 CRUD
  - [x] 需求状态流转与历史记录

## 10. 系统管理

### 前端
- [x] 组织/项目管理
- [x] 用户/角色管理
- [x] 日志列表（操作/登录）

### 后端
- [x] 组织/项目 CRUD
  - [x] 项目归属与数据隔离
- [x] 角色权限与数据权限
  - [x] 权限模板与继承规则
- [x] 日志查询与筛选
  - [x] 多条件检索与导出
- [x] DJI 组织/工作空间绑定信息对接（docs\\cn\\60.api-reference\\20.dock-to-cloud\\00.mqtt\\20.dock\\00.dock1\\20.organization.md、docs\\cn\\60.api-reference\\20.dock-to-cloud\\00.mqtt\\20.dock\\10.dock2\\20.organization.md）
  - [x] 平台组织与 DJI 工作空间映射
  - [x] 工作空间解绑/迁移流程
  - [x] 组织授权与数据隔离策略
- [x] Pilot 日志拉取与密钥管理（docs\\cn\\30.feature-set\\10.pilot-feature-set\\70.pull-pilot-log.md）
  - [x] 获取日志路径与加密 key 设置
  - [x] 日志解密/归档与下载
- [x] Pilot 第三方应用跳转（docs\\cn\\30.feature-set\\10.pilot-feature-set\\80.pilot-third-party-app.md）
  - [x] 白名单与安全校验

## 11. 个人中心

### 前端
- [x] 个人信息
- [x] 消息列表/详情
- [x] 修改密码

### 后端
- [x] 个人信息更新
  - [x] 手机/邮箱校验与绑定
- [x] 消息读写
  - [x] 消息状态与已读回执
- [x] 密码修改
  - [x] 密码强度与安全策略

## 12. 算法管理

### 前端
- [x] 算法库/实例列表
- [x] 参数配置表单
- [x] 启停操作
- [x] 告警模板管理

### 后端
- [x] 算法库与实例 CRUD
  - [x] 版本管理与依赖约束
- [x] 配置下发与灰度
  - [x] 灰度范围与回滚策略
- [x] 启停与回滚
  - [x] 运行状态监控与告警
- [x] 告警模板管理

## 13. 报表与统计

### 前端
- [x] 报表总览
- [x] 飞行统计/任务状态/排行
- [x] 导出入口
- [x] 巡检报告查看

### 后端
- [x] 统计总览接口
  - [x] 统计口径与缓存策略
- [x] 飞行统计与任务状态统计
  - [x] 统计维度与筛选
- [x] 排行榜接口
  - [x] 排行周期与去重规则
- [x] 巡检报告生成
  - [x] 报告模板与签名
- [x] 报表导出接口（CSV）

## 14. 登录/系统界面

### 前端
- [x] 登录页与错误提示
- [x] 作品介绍/系统版本

### 后端
- [x] 登录/退出/当前用户接口
  - [x] 登录失败次数限制
- [x] 系统版本信息接口
  - [x] 版本发布记录展示

## 15. 联调与测试
- [x] API 合约测试
  - [x] 请求/响应字段校验
- [x] WS 联调（遥测/告警/AI）
  - [x] 异常断链与重连用例
- [x] 大屏性能测试
  - [x] 指标刷新与渲染性能
- [x] 关键流程回归（计划→任务→监控）
  - [x] 正常/异常路径覆盖
- [x] DJI Cloud API 联调（设备/任务/遥测/媒体）
- [x] 回调验签/断线重连/消息幂等测试
- [x] 功能覆盖回归（feature-set 与 api-reference 对照）
- [x] Pilot HTTPS/WS 接口用例覆盖（地图/态势/航线/媒体）
  - [x] 地图元素增删改查与 WS 推送
  - [x] 地图元素权限/范围/过滤用例
  - [x] 态势感知拓扑拉取与消息推送
  - [x] 拓扑分页/缓存一致性验证
  - [x] 航线文件上传/下载/收藏
  - [x] 航线文件重名/权限/过期用例
  - [x] 媒体上传/回调/分组
  - [x] 媒体快传去重与凭证过期用例
- [x] Dock MQTT 接口用例覆盖（设备/航线/直播/DRC/日志/固件/HMS）
  - [x] 设备属性上报/设置/回执
  - [x] 任务下发/执行/取消与进度
  - [x] 直播开停/清晰度/镜头切换
  - [x] DRC 心跳/指令/异常处理
  - [x] HMS 告警与告警文案
  - [x] 固件升级与远程日志

## 16. 排期与优先级（建议）

### P0 - 接入与主链路打通（建议 2~4 周）
- [x] Cloud Adapter 基础接入（HTTP/MQTT/验签/Token）
- [x] 设备接入与状态同步（设备/组织/属性/心跳）
- [x] 任务下发与状态回传（Dock1/Dock2）
- [x] 直播链路可用（开始/停止/鉴权/播放）
- [x] 遥测推送与前端展示（WS + 回放基础）

### P1 - 业务闭环（建议 4~8 周）
- [x] 航线文件管理与 WPML 校验
- [x] 任务监控与告警处置闭环
- [x] 媒体上传/回调/索引与预览
- [x] 远程控制/DRC 与安全策略
- [x] HMS 告警分级与处置

### P2 - 运维与增强（建议 8~12 周）
- [x] 固件升级/远程日志/远程调试
- [x] 多机场协同与资源调度
- [x] 自定义飞行区与 AirSense 联动
- [x] 报表与统计体系
- [x] 监控指标与告警策略完善
