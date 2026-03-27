# 设备管理详细拆解

本文档对“设备管理”补充设备状态模型、绑定规则与心跳策略，并给出字段字典与接口示例。

## 1. 设备状态模型（建议）
设备状态：
- `online` 在线
- `offline` 离线
- `maintenance` 维护中
- `fault` 故障

派生状态：
- `batteryLow`：电量低（阈值可配置）
- `signalWeak`：信号弱

状态来源：
- 心跳上报（在线/离线）
- 遥测数据（电量/信号）
- 人工维护（维护中/故障）

## 2. 绑定规则（建议）
- 设备可绑定：机场、载荷、飞手（可选）
- 绑定唯一性：同一设备同一时间只能绑定一个机场
- 冲突处理：新绑定需先解绑旧关系
- 绑定历史：需记录绑定变更历史

## 3. 心跳策略（建议）
- 心跳周期：30~60 秒
- 离线判定：超过 3 个心跳周期未上报判离线
- 状态回写：离线事件写入设备状态并推送告警

## 4. 字段字典（核心）
设备字段：
- `deviceId`：设备 ID
- `sn`：序列号
- `model`：型号
- `status`：状态
- `battery`：电量
- `signal`：信号强度
- `airportId`：所属机场
- `lastSeenAt`：最后在线时间

机场字段：
- `airportId` `name`
- `status`（`online`/`offline`/`maintenance`）
- `lat` `lng` `address`
- `contact` `phone`

厂商字段：
- `vendorId` `name`
- `contact` `phone`
- `models`（支持机型列表）

## 4.1 飞行器属性映射（M30/M3D）
说明：飞行器属性通过 MQTT OSD/State 上报进入平台；原始报文会保存在 `mqtt_property_event`，关键业务字段落到 `mqtt_aircraft_snapshot` 并驱动设备心跳。

| DJI 字段路径 | 业务字段 | 说明 |
| --- | --- | --- |
| `latitude` | `mqtt_aircraft_snapshot.latitude` | 当前经纬度（WGS84） |
| `longitude` | `mqtt_aircraft_snapshot.longitude` | 当前经纬度（WGS84） |
| `height` | `mqtt_aircraft_snapshot.height` | 绝对高度（椭球高） |
| `elevation` | `mqtt_aircraft_snapshot.elevation` | 相对起飞点高度 |
| `horizontal_speed` | `mqtt_aircraft_snapshot.horizontal_speed` | 水平速度（m/s） |
| `vertical_speed` | `mqtt_aircraft_snapshot.vertical_speed` | 垂直速度（m/s） |
| `attitude_head` | `mqtt_aircraft_snapshot.heading` | 航向角（度） |
| `battery.capacity_percent` | `fleet_device.battery_level` / `mqtt_aircraft_snapshot.battery_percent` | 电量百分比 |
| `battery.remain_flight_time` | `mqtt_aircraft_snapshot.remain_flight_time` | 剩余飞行时间（秒） |
| `total_flight_time` | `mqtt_aircraft_snapshot.total_flight_time` | 累计飞行时间（秒） |
| `total_flight_distance` | `mqtt_aircraft_snapshot.total_flight_distance` | 累计飞行里程（米） |
| `mode_code` | `mqtt_aircraft_snapshot.mode_code` | 飞行器状态码 |
| `mode_code_reason` | `mqtt_aircraft_snapshot.mode_code_reason` | 状态原因码 |
| `home_distance` | `mqtt_aircraft_snapshot.home_distance` | 距离 Home 点（米） |
| `wind_speed` | `mqtt_aircraft_snapshot.wind_speed` | 风速（m/s） |
| `wind_direction` | `mqtt_aircraft_snapshot.wind_direction` | 风向枚举 |
| `track_id` | `mqtt_aircraft_snapshot.track_id` | 航迹 ID |
| `firmware_version` | `mqtt_aircraft_snapshot.firmware_version` | 固件版本 |

## 4.2 遥控器属性映射（RC Pro/其他 RC）
说明：Pilot 侧遥控器属性通过 MQTT OSD/State 上报进入平台；关键字段落到 `mqtt_rc_snapshot`。

| DJI 字段路径 | 业务字段 | 说明 |
| --- | --- | --- |
| `capacity_percent` | `mqtt_rc_snapshot.capacity_percent` | 遥控器电量百分比 |
| `latitude` | `mqtt_rc_snapshot.latitude` | 遥控器纬度 |
| `longitude` | `mqtt_rc_snapshot.longitude` | 遥控器经度 |
| `height` | `mqtt_rc_snapshot.height` | 遥控器椭球高度 |
| `firmware_version` | `mqtt_rc_snapshot.firmware_version` | 遥控器固件版本 |
| `live_status` | `mqtt_rc_snapshot.live_status` | 当前直播状态（JSON） |
| `wireless_link` | `mqtt_rc_snapshot.wireless_link` | 图传链路信息（JSON） |
| `live_capacity` | `mqtt_rc_snapshot.live_capacity` | 直播能力（JSON） |

## 4.3 设备资产台账（拓扑同步）
说明：设备拓扑 update_topo 事件会同步到资产台账 `fleet_device_asset`，用于资产盘点与设备关系追踪。

| DJI 字段路径 | 业务字段 | 说明 |
| --- | --- | --- |
| `gateway_sn` | `fleet_device_asset.gateway_sn` | 网关 SN |
| `sn` | `fleet_device_asset.device_sn` | 设备 SN |
| `domain` | `fleet_device_asset.domain` | 命名空间 |
| `type` | `fleet_device_asset.product_type` | 产品类型 |
| `sub_type` | `fleet_device_asset.product_sub_type` | 产品子类型 |
| `index` | `fleet_device_asset.channel_index` | 通道索引 |
| `thing_version` | `fleet_device_asset.thing_version` | 物模型版本 |
| `device_secret` | `fleet_device_asset.device_secret` | 设备密钥 |
| `nonce` | `fleet_device_asset.nonce` | 随机串 |
| `timestamp` | `fleet_device_asset.last_seen_at` | 最近上报时间 |

## 4.4 Flysafe 解禁证书
说明：通过 `unlock_license_list` 拉取的解禁证书会落库到 `mqtt_flysafe_license`，用于禁飞区解禁与授权追踪。

| DJI 字段路径 | 业务字段 | 说明 |
| --- | --- | --- |
| `common_fields.license_id` | `mqtt_flysafe_license.license_id` | 证书 ID |
| `common_fields.name` | `mqtt_flysafe_license.name` | 证书名称 |
| `common_fields.type` | `mqtt_flysafe_license.license_type` | 证书类型 |
| `common_fields.device_sn` | `mqtt_flysafe_license.device_sn` | 绑定设备 SN |
| `common_fields.begin_time` | `mqtt_flysafe_license.begin_time` | 有效期开始 |
| `common_fields.end_time` | `mqtt_flysafe_license.end_time` | 有效期结束 |
| `common_fields.enabled` | `mqtt_flysafe_license.enabled` | 是否启用 |
| `device_model_domain` | `mqtt_flysafe_license.device_model_domain` | 证书位置（机场/飞行器） |
| `consistence` | `mqtt_flysafe_license.consistence` | 与服务器一致性 |
| `licenses` | `mqtt_flysafe_license.detail` | 证书详情（JSON） |

## 4.5 Flysafe 配置变更审计
说明：平台下发 `unlock_license_*` 指令会写入 `mqtt_flysafe_audit`，用于追踪飞行安全配置变更与回执结果。

| 字段 | 业务字段 | 说明 |
| --- | --- | --- |
| `gateway_sn` | `mqtt_flysafe_audit.gateway_sn` | 网关 SN |
| `method` | `mqtt_flysafe_audit.method` | 指令方法 |
| `tid` | `mqtt_flysafe_audit.tid` | 指令 TID |
| `bid` | `mqtt_flysafe_audit.bid` | 指令 BID |
| `payload` | `mqtt_flysafe_audit.payload` | 指令参数（JSON） |
| `status` | `mqtt_flysafe_audit.status` | 审计状态（SENT/EXECUTED/FAILED） |
| `result` | `mqtt_flysafe_audit.result` | 回执结果码 |
| `reported_at` | `mqtt_flysafe_audit.reported_at` | 回执时间 |

## 4.6 禁飞区数据版本与覆盖优先级
说明：`unlock_license_list` 回执会生成版本快照 `mqtt_flysafe_version`，版本哈希基于证书 ID + 启用状态 + 有效期进行计算。

| 字段 | 业务字段 | 说明 |
| --- | --- | --- |
| `device_model_domain` | `mqtt_flysafe_version.device_model_domain` | 数据域（0=机场，3=飞行器） |
| `version_hash` | `mqtt_flysafe_version.version_hash` | 版本哈希 |
| `license_count` | `mqtt_flysafe_version.license_count` | 证书数量 |
| `reported_at` | `mqtt_flysafe_version.reported_at` | 版本上报时间 |

覆盖优先级规则：
- `device_model_domain=0`（机场）优先于 `device_model_domain=3`（飞行器）
- 查询同一 licenseId 时按 `device_model_domain` 升序返回

告警联动规则：
- `consistence=false`：生成 `FLYSAFE_INCONSISTENT` 告警
- `enabled=true` 且 `end_time` 已过期：生成 `FLYSAFE_LICENSE_EXPIRED_{licenseId}` 告警

## 4.7 AirSense 目标探测
说明：设备上报 `airsense_warning` 会落库到 `mqtt_airsense_event`，并在危险等级达到阈值时推送告警。

| DJI 字段路径 | 业务字段 | 说明 |
| --- | --- | --- |
| `icao` | `mqtt_airsense_event.icao` | 飞机 ICAO |
| `warning_level` | `mqtt_airsense_event.warning_level` | 告警等级 |
| `latitude` | `mqtt_airsense_event.latitude` | 纬度 |
| `longitude` | `mqtt_airsense_event.longitude` | 经度 |
| `altitude` | `mqtt_airsense_event.altitude` | 绝对高度 |
| `altitude_type` | `mqtt_airsense_event.altitude_type` | 高度类型 |
| `heading` | `mqtt_airsense_event.heading` | 航向 |
| `relative_altitude` | `mqtt_airsense_event.relative_altitude` | 相对高度 |
| `vert_trend` | `mqtt_airsense_event.vert_trend` | 变化趋势 |
| `distance` | `mqtt_airsense_event.distance` | 水平距离 |
| `data` | `mqtt_airsense_event.payload` | 原始数据（JSON） |

告警阈值与去重：
- `warning_level >= mqtt.airsense.warning-threshold` 触发告警推送
- 同一 `gateway_sn + icao + warning_level` 在抑制窗口内只推送一次

## 4.8 自定义飞行区
说明：飞行区文件、同步状态与飞行器位置均会落库，便于回溯与可视化。

文件列表（`flight_areas_get`）：

| DJI 字段路径 | 业务字段 | 说明 |
| --- | --- | --- |
| `files.name` | `mqtt_flight_area_file.name` | 文件名 |
| `files.checksum` | `mqtt_flight_area_file.checksum` | SHA256 摘要 |
| `files.url` | `mqtt_flight_area_file.url` | 下载地址 |
| `files.size` | `mqtt_flight_area_file.size` | 文件大小 |
| `files.checksum` | `mqtt_flight_area_file.version_hash` | 版本哈希 |

同步进度（`flight_areas_sync_progress`）：

| DJI 字段路径 | 业务字段 | 说明 |
| --- | --- | --- |
| `status` | `mqtt_flight_area_sync.status` | 同步状态 |
| `reason` | `mqtt_flight_area_sync.reason` | 失败原因码 |
| `file.name` | `mqtt_flight_area_sync.file_name` | 文件名 |
| `file.checksum` | `mqtt_flight_area_sync.checksum` | 文件摘要 |

飞行器位置（`flight_areas_drone_location`）：

| DJI 字段路径 | 业务字段 | 说明 |
| --- | --- | --- |
| `drone_locations.area_id` | `mqtt_flight_area_drone_location.area_id` | 区域 ID |
| `drone_locations.area_distance` | `mqtt_flight_area_drone_location.area_distance` | 距离边界 |
| `drone_locations.is_in_area` | `mqtt_flight_area_drone_location.is_in_area` | 是否在区域内 |

## 4.9 HMS 健康告警
说明：设备上报 `hms` 告警列表，平台记录当前告警并自动闭环。

| DJI 字段路径 | 业务字段 | 说明 |
| --- | --- | --- |
| `list.code` | `mqtt_hms_alert.code` | 告警码 |
| `list.level` | `mqtt_hms_alert.level` | 等级 |
| `list.module` | `mqtt_hms_alert.module` | 模块 |
| `list.in_the_sky` | `mqtt_hms_alert.in_the_sky` | 是否飞行 |
| `list.device_type` | `mqtt_hms_alert.device_type` | 设备类型 |
| `list.imminent` | `mqtt_hms_alert.imminent` | 是否及时性 |
| `list.args` | `mqtt_hms_alert.args` | 文案变量（JSON） |
| `list.code` | `mqtt_hms_alert.message_key` | 文案 Key |
| `list.code` | `mqtt_hms_alert.message` | 文案内容（可选） |

闭环与去重规则：
- HMS 上报为全量告警，缺失的告警会被标记为 `CLEARED`
- 相同告警在抑制窗口内仅推送一次

文案解析：
- 支持配置 `mqtt.hms.message-map-path` 指向 `hms.json`，自动解析文案模板

分级与升级策略：
- 基础等级依据 `level` 映射（0=info，1=info，2=warning）
- 若 `in_the_sky=1` 或 `imminent=1`，升级为 `critical`

处置流程：
- 支持将告警状态更新为 `ACKED` 或 `CLOSED`

## 4.10 远程调试
说明：调试模式开关指令会记录审计日志与会话状态，支持超时自动回滚。

调试审计（`mqtt_debug_audit`）：

| 字段 | 业务字段 | 说明 |
| --- | --- | --- |
| `gateway_sn` | `mqtt_debug_audit.gateway_sn` | 网关 SN |
| `method` | `mqtt_debug_audit.method` | 调试指令 |
| `tid` | `mqtt_debug_audit.tid` | TID |
| `operator` | `mqtt_debug_audit.operator` | 操作人 |
| `payload` | `mqtt_debug_audit.payload` | 指令参数 |
| `status` | `mqtt_debug_audit.status` | 状态 |
| `result` | `mqtt_debug_audit.result` | 回执码 |

调试会话（`mqtt_debug_session`）：

| 字段 | 业务字段 | 说明 |
| --- | --- | --- |
| `gateway_sn` | `mqtt_debug_session.gateway_sn` | 网关 SN |
| `status` | `mqtt_debug_session.status` | OPEN/CLOSED/EXPIRED |
| `opened_at` | `mqtt_debug_session.opened_at` | 开启时间 |
| `expires_at` | `mqtt_debug_session.expires_at` | 超时时间 |
| `closed_at` | `mqtt_debug_session.closed_at` | 关闭时间 |
| `last_tid` | `mqtt_debug_session.last_tid` | 最近指令 TID |

权限与回滚策略：
- 调试指令可通过 `mqtt.debug.permission-enabled` 与 `mqtt.debug.permission` 控制权限
- 超时自动触发 `debug_mode_close` 并记录审计

## 4.11 固件升级
说明：平台下发 `ota_create` 会生成升级任务记录，设备上报 `ota_progress` 更新进度与状态。

升级任务（`mqtt_firmware_task`）：

| 字段 | 业务字段 | 说明 |
| --- | --- | --- |
| `gateway_sn` | `mqtt_firmware_task.gateway_sn` | 网关 SN |
| `tid` | `mqtt_firmware_task.tid` | 升级任务 TID |
| `status` | `mqtt_firmware_task.status` | 任务状态（sent/in_progress/ok/failed 等） |
| `result` | `mqtt_firmware_task.result` | 结果码 |
| `progress.percent` | `mqtt_firmware_task.progress_percent` | 进度百分比 |
| `progress.step_key` | `mqtt_firmware_task.step_key` | 当前步骤 |
| `data` | `mqtt_firmware_task.payload` | 下发参数（JSON） |
| `output` | `mqtt_firmware_task.output` | 进度输出（JSON） |
| `rollback_payload` | `mqtt_firmware_task.rollback_payload` | 回滚参数（JSON） |
| `rollback_tid` | `mqtt_firmware_task.rollback_tid` | 回滚任务 TID |
| `rollback_status` | `mqtt_firmware_task.rollback_status` | 回滚状态 |

前置检查与窗口策略（配置项）：
- `mqtt.firmware.precheck.min-battery-percent`：最低电量阈值
- `mqtt.firmware.precheck.min-temperature` / `mqtt.firmware.precheck.max-temperature`：温度范围
- `mqtt.firmware.window-start` / `mqtt.firmware.window-end`：升级窗口（HH:mm）
- `mqtt.firmware.avoid-running-task`：任务执行中避免升级
- `mqtt.firmware.allowed-domains` / `mqtt.firmware.require-https`：升级包来源校验
- `mqtt.firmware.retry.max`：失败重试次数
- `mqtt.firmware.forbid-rollback`：禁止版本回滚

失败回滚说明：
- 支持在 `ota_create` 参数中传入 `rollback`（包含 `devices` 列表）用于失败后自动回滚
- 若未提供回滚参数，则任务标记为 `SKIPPED_MISSING` 以提示人工处理

示例（带回滚参数）：
```json
{
  "gatewaySn": "dock_sn",
  "method": "ota_create",
  "data": {
    "devices": [
      {
        "sn": "drone_sn",
        "product_version": "1.02.300",
        "file_url": "https://files.example.com/fw/drone_1.02.300.zip",
        "md5": "abcdefabcdefabcdefabcdefabcdefab",
        "file_size": 653467234,
        "file_name": "drone_1.02.300.zip",
        "firmware_upgrade_type": 2
      }
    ],
    "rollback": {
      "devices": [
        {
          "sn": "drone_sn",
          "product_version": "1.02.100",
          "file_url": "https://files.example.com/fw/drone_1.02.100.zip",
          "md5": "0123456789abcdef0123456789abcdef",
          "file_size": 650000000,
          "file_name": "drone_1.02.100.zip",
          "firmware_upgrade_type": 3
        }
      ]
    }
  }
}
```

## 4.12 远程日志
说明：`fileupload_list` 回执用于构建日志索引，`fileupload_progress` 用于追踪上传进度。

日志索引（`mqtt_file_upload_log`）：

| DJI 字段路径 | 业务字段 | 说明 |
| --- | --- | --- |
| `files.device_sn` | `mqtt_file_upload_log.device_sn` | 设备 SN |
| `files.module` | `mqtt_file_upload_log.module` | 模块（0=飞行器，3=机场） |
| `list.boot_index` | `mqtt_file_upload_log.boot_index` | 文件索引 |
| `list.start_time` | `mqtt_file_upload_log.start_time` | 开始时间 |
| `list.end_time` | `mqtt_file_upload_log.end_time` | 结束时间 |
| `list.size` | `mqtt_file_upload_log.size` | 文件大小 |

上传进度（`mqtt_file_upload_progress`）：

| DJI 字段路径 | 业务字段 | 说明 |
| --- | --- | --- |
| `ext.files.device_sn` | `mqtt_file_upload_progress.device_sn` | 设备 SN |
| `ext.files.module` | `mqtt_file_upload_progress.module` | 模块 |
| `ext.files.key` | `mqtt_file_upload_progress.object_key` | 对象存储 Key |
| `ext.files.fingerprint` | `mqtt_file_upload_progress.fingerprint` | 文件指纹 |
| `ext.files.progress.progress` | `mqtt_file_upload_progress.progress` | 进度 |
| `ext.files.progress.status` | `mqtt_file_upload_progress.status` | 状态 |
| `ext.files.progress.finish_time` | `mqtt_file_upload_progress.finish_time` | 完成时间 |

日志对象索引（`mqtt_log_file`）：

| 字段 | 业务字段 | 说明 |
| --- | --- | --- |
| `object_key` | `mqtt_log_file.object_key` | 对象存储 Key |
| `fingerprint` | `mqtt_log_file.fingerprint` | 文件指纹 |
| `progress` | `mqtt_log_file.progress` | 上传进度 |
| `completed_at` | `mqtt_log_file.completed_at` | 完成时间 |
| `expires_at` | `mqtt_log_file.expires_at` | 过期时间 |

下载审计（`mqtt_log_download_audit`）：

| 字段 | 业务字段 | 说明 |
| --- | --- | --- |
| `operator` | `mqtt_log_download_audit.operator` | 操作人 |
| `remote_ip` | `mqtt_log_download_audit.remote_ip` | IP |
| `status` | `mqtt_log_download_audit.status` | ALLOWED/DENIED |
| `reason` | `mqtt_log_download_audit.reason` | 拒绝原因 |

日志权限与脱敏（配置项）：
- `mqtt.log.redact-enabled`：是否启用脱敏
- `mqtt.log.redact-visible-suffix`：保留后缀长度
- `mqtt.log.download.base-url`：下载基准地址（可选）
- `mqtt.log.retention-days`：日志保留天数
- `mqtt.log.interrupt-threshold-seconds`：中断判定阈值

## 4.13 PSDK/ESDK 自定义数据
说明：`custom_data_transmission_from_psdk/esdk` 上报与 `custom_data_transmission_to_psdk/esdk` 下发都会记录到 `mqtt_custom_data`。

| 字段 | 业务字段 | 说明 |
| --- | --- | --- |
| `gateway_sn` | `mqtt_custom_data.gateway_sn` | 网关 SN |
| `source` | `mqtt_custom_data.source` | PSDK/ESDK |
| `direction` | `mqtt_custom_data.direction` | FROM/TO |
| `value` | `mqtt_custom_data.value` | 数据内容 |

安全与兼容（配置项）：
- `mqtt.custom-data.signature-required` / `mqtt.custom-data.signature-secret` / `mqtt.custom-data.signature-skew-seconds`
- `mqtt.custom-data.rate-limit.window-seconds` / `mqtt.custom-data.rate-limit.max`
- `mqtt.custom-data.allowed-formats`（plain/json/base64）
- `mqtt.custom-data.version-required` / `mqtt.custom-data.allowed-versions` / `mqtt.custom-data.version-fields`
- `mqtt.custom-data.inbound-validate`

## 5. 维护计划与记录（建议）
维护计划字段：
- `planId` `deviceId`
- `title` `content`
- `startAt` `endAt`
- `status`（`scheduled`/`in_progress`/`completed`/`canceled`）

维护记录字段：
- `recordId` `deviceId`
- `content` `operatorId`
- `createdAt`

示例：
```json
{
  "planId": "mp_001",
  "deviceId": "d_001",
  "title": "季度保养",
  "content": "更换电池、检查桨叶",
  "startAt": "2026-02-01T09:00:00+08:00",
  "endAt": "2026-02-01T11:00:00+08:00",
  "status": "scheduled"
}
```

## 6. 设备异常反馈（建议）
字段：
- `feedbackId` `deviceId`
- `type`（`battery`/`signal`/`hardware`/`other`）
- `severity`（`low`/`medium`/`high`）
- `description`
- `reporterId`
- `createdAt`

示例：
```json
{
  "feedbackId": "fb_001",
  "deviceId": "d_001",
  "type": "signal",
  "severity": "high",
  "description": "飞行中信号持续丢失",
  "reporterId": "u_001",
  "createdAt": "2026-01-20T10:12:00+08:00"
}
```

## 7. 接口示例

### 7.1 设备详情
`GET /api/devices/{deviceId}`

响应示例：
```json
{
  "deviceId": "d_001",
  "sn": "SN001",
  "model": "DJI-X",
  "status": "online",
  "battery": 78,
  "signal": 90,
  "airportId": "a_001",
  "lastSeenAt": "2026-01-10T09:00:00+08:00"
}
```

### 7.2 绑定设备
`POST /api/device-bindings`

请求示例：
```json
{
  "deviceId": "d_001",
  "targetId": "a_001",
  "type": "airport"
}
```

响应示例：
```json
{
  "bindingId": "b_001",
  "status": "bound"
}
```

### 7.3 维护计划
`GET /api/maintenance-plans?deviceId=&status=`

`POST /api/maintenance-plans`

### 7.4 维护记录
`GET /api/maintenance-records?deviceId=&page=`

`POST /api/maintenance-records`

### 7.5 异常反馈
`GET /api/device-feedback?deviceId=&severity=`

`POST /api/device-feedback`

## 8. 验收要点
- 心跳离线判定准确
- 绑定冲突提示正确
- 状态与遥测一致
- 维护计划状态流转清晰
- 异常反馈可追溯
