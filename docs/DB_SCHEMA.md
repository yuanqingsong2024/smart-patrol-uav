# 数据库表设计（核心表）

本文档提供核心业务表结构与索引建议，面向计划/任务/设备/资源/用户等模块。

## 1. 用户与权限（系统管理）

### system_org
- `id` (PK, bigserial)
- `name` (varchar(128))
- `status` (varchar(16))
- `parent_id` (bigint)
- `created_at` `updated_at` (timestamp)

### system_project
- `id` (PK, bigserial)
- `org_id` (FK -> system_org.id)
- `name` (varchar(128))
- `status` (varchar(16))
- `created_at` `updated_at` (timestamp)

### system_user_profile
- `id` (PK, bigserial)
- `org_id` (FK -> system_org.id)
- `name` (varchar(64))
- `email` (varchar(128), unique)
- `phone` (varchar(20))
- `status` (varchar(16))
- `created_at` `updated_at` (timestamp)

### system_role
- `id` (PK, bigserial)
- `name` (varchar(64), unique)
- `permissions` (text, 逗号分隔)
- `created_at` `updated_at` (timestamp)

## 2. 设备与人员

### devices
- `device_id` (PK, varchar(32))
- `sn` (varchar(64), unique)
- `model` (varchar(64))
- `status` (varchar(16))
- `battery` (int)
- `signal` (int)
- `airport_id` (FK -> airports.airport_id)
- `last_seen_at` (timestamp)
- `created_at` `updated_at` (timestamp)
索引：`idx_devices_status`, `idx_devices_airport`

### airports
- `airport_id` (PK, varchar(32))
- `name` (varchar(64))
- `location` (varchar(128))
- `status` (varchar(16))
- `created_at` `updated_at` (timestamp)

### vendors
- `vendor_id` (PK, varchar(32))
- `name` (varchar(64))
- `contact` (varchar(64))

### pilots
- `pilot_id` (PK, varchar(32))
- `name` (varchar(64))
- `status` (varchar(16))
- `license_no` (varchar(64), unique)
- `license_type` (varchar(32))
- `valid_to` (date)

### pilot_assignments
- `assignment_id` (PK, varchar(32))
- `pilot_id` (FK -> pilots.pilot_id)
- `task_id` (FK -> tasks.task_id)
- `device_id` (FK -> devices.device_id)
- `start_at` `end_at` (timestamp)
索引：`idx_pilot_assignments_pilot_time`

## 3. 计划与任务

### plans
- `plan_id` (PK, varchar(32))
- `name` (varchar(128))
- `status` (varchar(16))
- `project_id` (FK -> projects.project_id)
- `region_id` (varchar(32))
- `route_id` (FK -> routes.route_id)
- `schedule_rule` (jsonb)
- `created_at` `updated_at` (timestamp)
索引：`idx_plans_status`, `idx_plans_project`

### plan_approvals
- `approval_id` (PK, varchar(32))
- `plan_id` (FK -> plans.plan_id)
- `result` (varchar(16))
- `reason` (varchar(256))
- `reviewer_id` (FK -> users.user_id)
- `reviewed_at` (timestamp)

### plan_schedule
- `schedule_id` (PK, varchar(32))
- `plan_id` (FK -> plans.plan_id)
- `run_at` (timestamp)
- `window_start` `window_end` (timestamp)
- `status` (varchar(16))
索引：`idx_schedule_plan_run`

### tasks
- `task_id` (PK, varchar(32))
- `name` (varchar(128))
- `status` (varchar(16))
- `plan_id` (FK -> plans.plan_id)
- `route_id` (FK -> routes.route_id)
- `device_id` (FK -> devices.device_id)
- `pilot_id` (FK -> pilots.pilot_id)
- `start_at` `end_at` (timestamp)
- `progress` (int)
索引：`idx_tasks_status`, `idx_tasks_plan`

### task_audits
- `audit_id` (PK, varchar(32))
- `task_id` (FK -> tasks.task_id)
- `operator_id` (FK -> users.user_id)
- `action` (varchar(32))
- `before_status` `after_status` (varchar(16))
- `reason` (varchar(256))
- `created_at` (timestamp)

## 4. 航线与预演

### routes
- `route_id` (PK, varchar(32))
- `name` (varchar(128))
- `type` (varchar(32))
- `project_id` (FK -> projects.project_id)

### route_waypoints
- `waypoint_id` (PK, varchar(32))
- `route_id` (FK -> routes.route_id)
- `idx` (int)
- `lat` `lng` (decimal(10,6))
- `altitude` `speed` (int)

### route_simulations
- `simulation_id` (PK, varchar(32))
- `route_id` (FK -> routes.route_id)
- `total_distance` (int)
- `total_time` (int)
- `battery_usage` (int)
- `risk_score` (int)
- `risk_level` (varchar(16))

## 5. 资源/媒体库

### media
- `media_id` (PK, varchar(32))
- `type` (varchar(16))
- `name` (varchar(256))
- `size` (bigint)
- `bucket` (varchar(64))
- `object_key` (varchar(512))
- `created_at` (timestamp)
索引：`idx_media_type`

### media_stream_index
- `id` (PK, bigserial)
- `stream_id` (varchar(64))
- `media_id` (bigint)
- `project_id` (varchar(64))
- `task_id` `device_id` (bigint)
- `type` `status` (varchar(32))
- `name` (varchar(256))
- `url` (text)
- `protocol` `source` (varchar(32))
- `started_at` `ended_at` `expires_at` (timestamp)
索引：`idx_media_stream_type`, `idx_media_stream_status`, `idx_media_stream_task`

### media_fingerprint
- `id` (PK, bigserial)
- `fingerprint` (varchar(128), unique)
- `media_id` (bigint)
- `object_key` (varchar(512))
- `size` (bigint)
- `checksum` (varchar(128))
- `created_at` `updated_at` (timestamp)

### media_waypoint_file
- `id` (PK, bigserial)
- `media_id` (bigint)
- `project_id` (varchar(64))
- `task_id` (bigint)
- `name` (varchar(256))
- `object_key` `bucket` (varchar)
- `size` `checksum` (bigint/varchar)
- `status` (varchar(32))
- `favorite` (boolean)
- `uploaded_at` `expires_at` (timestamp)

## 6. 客户与需求

### customers
- `customer_id` (PK, varchar(32))
- `name` (varchar(128))
- `status` (varchar(16))
- `contact` (varchar(64))
- `phone` (varchar(20))

### customer_requests
- `request_id` (PK, varchar(32))
- `customer_id` (FK -> customers.customer_id)
- `priority` (varchar(16))
- `status` (varchar(16))
- `description` (text)

### customer_request_history
- `id` (PK, bigserial)
- `request_id` (FK -> customer_requests.request_id)
- `before_status` `after_status` (varchar(16))
- `note` (varchar(128))
- `changed_at` (timestamp)

## 7. 日志

### op_log
- `id` (PK, bigserial)
- `operator_id` (FK -> users.user_id)
- `action` (varchar(128))
- `target_id` (varchar(128))
- `result` (varchar(16))
- `message` (varchar(256))
- `remote_ip` (varchar(64))
- `user_agent` (varchar(256))
- `created_at` `updated_at` (timestamp)
索引：`idx_op_logs_operator`

### login_log
- `id` (PK, bigserial)
- `user_id` (FK -> users.user_id)
- `ip` (varchar(64))
- `device` (varchar(256))
- `result` (varchar(16))
- `reason` (varchar(128))
- `created_at` `updated_at` (timestamp)
索引：`idx_login_logs_user`

## 8. 个人中心

### profile_user
- `id` (PK, bigserial)
- `user_id` (varchar(64), unique)
- `name` (varchar(64))
- `email` (varchar(128))
- `phone` (varchar(20))
- `created_at` `updated_at` (timestamp)

### profile_message
- `id` (PK, bigserial)
- `title` (varchar(128))
- `content` (text)
- `created_at` `updated_at` (timestamp)

### profile_message_read
- `id` (PK, bigserial)
- `message_id` (FK -> profile_message.id)
- `user_id` (varchar(64))
- `read_at` (timestamp)
- `created_at` `updated_at` (timestamp)
索引：`uq_profile_message_read` (`message_id`, `user_id`)

## 9. 算法管理

### algorithm_library
- `id` (PK, bigserial)
- `name` (varchar(128), unique)
- `vendor` (varchar(128))
- `version` (varchar(64))
- `status` (varchar(16))
- `dependencies` (text, 逗号分隔)
- `created_at` `updated_at` (timestamp)

### algorithm_instance
- `id` (PK, bigserial)
- `library_id` (FK -> algorithm_library.id)
- `name` (varchar(128))
- `status` (varchar(16))
- `project_id` (varchar(64))
- `region_id` (varchar(64))
- `config_params` (jsonb/text)
- `traffic_percent` (int)
- `version` (varchar(64))
- `last_version` (varchar(64))
- `created_at` `updated_at` (timestamp)
索引：`idx_algorithm_instance_library`, `idx_algorithm_instance_status`

### algorithm_instance_health
- `id` (PK, bigserial)
- `instance_id` (FK -> algorithm_instance.id, unique)
- `status` (varchar(16))
- `message` (varchar(256))
- `last_heartbeat` (timestamp)
- `created_at` `updated_at` (timestamp)
索引：`idx_algorithm_instance_health_status`

### algorithm_instance_health_log
- `id` (PK, bigserial)
- `instance_id` (FK -> algorithm_instance.id)
- `status` (varchar(16))
- `message` (varchar(256))
- `heartbeat_at` (timestamp)
- `created_at` `updated_at` (timestamp)
索引：`idx_algorithm_instance_health_log_instance`, `idx_algorithm_instance_health_log_heartbeat`

### algorithm_alert_template
- `id` (PK, bigserial)
- `code` (varchar(64), unique)
- `name` (varchar(128))
- `level` (varchar(16))
- `reason` (varchar(256))
- `status` (varchar(16))
- `created_at` `updated_at` (timestamp)
索引：`idx_algorithm_alert_template_status`

## 10. 报表与统计

### report_inspection
- `id` (PK, bigserial)
- `task_id` (FK -> task.id)
- `device_id` (FK -> fleet_device.id)
- `title` (varchar(128))
- `summary` (varchar(256))
- `metrics` (jsonb/text)
- `template_code` (varchar(64))
- `signature` (varchar(64))
- `file_url` (varchar(256))
- `preview_url` (varchar(256))
- `created_at` `updated_at` (timestamp)
索引：`idx_report_inspection_task`, `idx_report_inspection_device`
