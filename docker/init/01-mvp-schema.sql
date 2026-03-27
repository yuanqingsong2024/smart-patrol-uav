-- Full schema for Smart Patrol backend (PostgreSQL)

CREATE TABLE IF NOT EXISTS algorithm_alert_template (
  id bigserial PRIMARY KEY,
  code varchar(255),
  name varchar(255),
  level varchar(255),
  reason text,
  status varchar(255),
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS algorithm_instance (
  id bigserial PRIMARY KEY,
  library_id bigint,
  name varchar(255),
  status varchar(32),
  project_id varchar(255),
  region_id varchar(255),
  config_params text,
  traffic_percent int,
  version varchar(255),
  last_version varchar(255),
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS algorithm_instance_health (
  id bigserial PRIMARY KEY,
  instance_id bigint,
  status varchar(255),
  message text,
  last_heartbeat timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS algorithm_instance_health_log (
  id bigserial PRIMARY KEY,
  instance_id bigint,
  status varchar(255),
  message text,
  heartbeat_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS algorithm_library (
  id bigserial PRIMARY KEY,
  name varchar(255),
  vendor varchar(255),
  version varchar(255),
  status varchar(32),
  dependencies text,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS customer (
  id bigserial PRIMARY KEY,
  name varchar(255),
  status varchar(32),
  contact varchar(255),
  phone varchar(255),
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS customer_request (
  id bigserial PRIMARY KEY,
  customer_id bigint,
  priority varchar(32),
  status varchar(32),
  description text,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS customer_request_history (
  id bigserial PRIMARY KEY,
  request_id bigint,
  before_status varchar(255),
  after_status varchar(255),
  note text,
  changed_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS fleet_device (
  id bigserial PRIMARY KEY,
  serial_number varchar(255),
  name varchar(255),
  status varchar(32),
  battery_level int,
  health_status varchar(255),
  last_seen_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS fleet_device_asset (
  id bigserial PRIMARY KEY,
  gateway_sn varchar(255),
  device_sn varchar(255),
  device_role varchar(255),
  domain varchar(255),
  product_type int,
  product_sub_type int,
  channel_index varchar(255),
  thing_version varchar(255),
  device_secret varchar(255),
  nonce varchar(255),
  last_seen_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS fleet_device_binding (
  id bigserial PRIMARY KEY,
  device_id bigint,
  dock_id bigint,
  status varchar(255),
  bound_at timestamptz,
  unbound_at timestamptz,
  note text,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS fleet_device_binding_code (
  id bigserial PRIMARY KEY,
  device_sn varchar(255),
  binding_code varchar(255),
  status varchar(255),
  expires_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS fleet_device_org_binding (
  id bigserial PRIMARY KEY,
  device_sn varchar(255),
  gateway_sn varchar(255),
  organization_id varchar(255),
  organization_name varchar(255),
  device_callsign varchar(255),
  is_bound boolean,
  last_reported_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS fleet_dock (
  id bigserial PRIMARY KEY,
  name varchar(255),
  code varchar(255),
  status varchar(32),
  vendor_id bigint,
  location varchar(255),
  description text,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS fleet_issue (
  id bigserial PRIMARY KEY,
  target_type varchar(255),
  target_id bigint,
  title varchar(255),
  level varchar(255),
  status varchar(255),
  description text,
  reported_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS fleet_maintenance_plan (
  id bigserial PRIMARY KEY,
  target_type varchar(255),
  target_id bigint,
  title varchar(255),
  scheduled_at timestamptz,
  status varchar(255),
  description text,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS fleet_maintenance_record (
  id bigserial PRIMARY KEY,
  plan_id bigint,
  target_type varchar(255),
  target_id bigint,
  performed_at timestamptz,
  engineer varchar(255),
  result text,
  notes text,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS fleet_vendor (
  id bigserial PRIMARY KEY,
  name varchar(255),
  code varchar(255),
  status varchar(32),
  contact varchar(255),
  phone varchar(255),
  description text,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS login_log (
  id bigserial PRIMARY KEY,
  user_id varchar(255),
  ip varchar(255),
  device varchar(255),
  result text,
  reason text,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS media_asset (
  id bigserial PRIMARY KEY,
  project_id varchar(255),
  plan_id bigint,
  task_id bigint,
  type varchar(255),
  name varchar(255),
  size bigint,
  content_type text,
  bucket varchar(255),
  object_key text,
  checksum text,
  source varchar(255),
  status varchar(32),
  deleted_at timestamptz,
  purged_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS media_fingerprint (
  id bigserial PRIMARY KEY,
  fingerprint varchar(255),
  media_id bigint,
  object_key text,
  size bigint,
  checksum text,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS media_stream_index (
  id bigserial PRIMARY KEY,
  stream_id varchar(255),
  media_id bigint,
  project_id varchar(255),
  task_id bigint,
  device_id bigint,
  type varchar(255),
  name varchar(255),
  url text,
  protocol varchar(255),
  source varchar(255),
  status varchar(255),
  started_at timestamptz,
  ended_at timestamptz,
  expires_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS media_upload_session (
  id bigserial PRIMARY KEY,
  upload_id varchar(255),
  request_id varchar(255),
  media_id bigint,
  bucket varchar(255),
  object_key text,
  status varchar(32),
  expires_at timestamptz,
  callback_at timestamptz,
  signature text,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS media_waypoint_file (
  id bigserial PRIMARY KEY,
  media_id bigint,
  project_id varchar(255),
  task_id bigint,
  name varchar(255),
  object_key text,
  bucket varchar(255),
  size bigint,
  checksum text,
  status varchar(255),
  favorite boolean,
  source varchar(255),
  uploaded_at timestamptz,
  expires_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS mqtt_aircraft_snapshot (
  id bigserial PRIMARY KEY,
  device_sn varchar(255),
  gateway_sn varchar(255),
  reported_at timestamptz,
  latitude double precision,
  longitude double precision,
  height double precision,
  elevation double precision,
  horizontal_speed double precision,
  vertical_speed double precision,
  battery_percent int,
  remain_flight_time int,
  total_flight_time double precision,
  total_flight_distance double precision,
  mode_code int,
  mode_code_reason int,
  home_distance double precision,
  wind_speed double precision,
  wind_direction int,
  heading double precision,
  track_id varchar(255),
  firmware_version varchar(255),
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS mqtt_airsense_event (
  id bigserial PRIMARY KEY,
  gateway_sn varchar(255),
  icao varchar(255),
  warning_level int,
  latitude double precision,
  longitude double precision,
  altitude int,
  altitude_type int,
  heading double precision,
  relative_altitude int,
  vert_trend int,
  distance int,
  payload text,
  reported_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS mqtt_custom_data (
  id bigserial PRIMARY KEY,
  gateway_sn varchar(255),
  source varchar(255),
  direction varchar(255),
  value varchar(255),
  tid varchar(255),
  bid varchar(255),
  reported_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS mqtt_debug_audit (
  id bigserial PRIMARY KEY,
  gateway_sn varchar(255),
  method varchar(255),
  tid varchar(255),
  bid varchar(255),
  operator varchar(255),
  payload text,
  status varchar(255),
  result int,
  reported_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS mqtt_debug_session (
  id bigserial PRIMARY KEY,
  gateway_sn varchar(255),
  status varchar(255),
  opened_at timestamptz,
  expires_at timestamptz,
  closed_at timestamptz,
  last_tid varchar(255),
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS mqtt_dock_command_event (
  id bigserial PRIMARY KEY,
  gateway_sn varchar(255),
  method varchar(255),
  tid varchar(255),
  bid varchar(255),
  result int,
  status varchar(255),
  progress_percent int,
  step_key varchar(255),
  output text,
  reported_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS mqtt_dock_config (
  id bigserial PRIMARY KEY,
  gateway_sn varchar(255),
  app_id varchar(255),
  app_key varchar(255),
  app_license varchar(255),
  ntp_server_host varchar(255),
  ntp_server_port int,
  ntp_fallback_used boolean,
  reported_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS mqtt_file_upload_log (
  id bigserial PRIMARY KEY,
  gateway_sn varchar(255),
  device_sn varchar(255),
  module int,
  boot_index int,
  start_time timestamptz,
  end_time timestamptz,
  size int,
  result int,
  tid varchar(255),
  reported_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS mqtt_file_upload_progress (
  id bigserial PRIMARY KEY,
  gateway_sn varchar(255),
  device_sn varchar(255),
  module int,
  object_key text,
  fingerprint varchar(255),
  size int,
  progress int,
  status varchar(255),
  result int,
  upload_rate int,
  finish_time timestamptz,
  current_step int,
  total_step int,
  tid varchar(255),
  reported_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS mqtt_firmware_task (
  id bigserial PRIMARY KEY,
  gateway_sn varchar(255),
  tid varchar(255),
  bid varchar(255),
  status varchar(255),
  result int,
  progress_percent int,
  step_key varchar(255),
  payload text,
  output text,
  rollback_payload text,
  rollback_tid varchar(255),
  rollback_status varchar(255),
  rollback_at timestamptz,
  reported_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS mqtt_flight_area_drone_location (
  id bigserial PRIMARY KEY,
  gateway_sn varchar(255),
  area_id varchar(255),
  area_distance double precision,
  is_in_area boolean,
  reported_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS mqtt_flight_area_file (
  id bigserial PRIMARY KEY,
  gateway_sn varchar(255),
  name varchar(255),
  checksum text,
  url text,
  size int,
  valid boolean,
  status varchar(255),
  version_hash varchar(255),
  reported_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS mqtt_flight_area_sync (
  id bigserial PRIMARY KEY,
  gateway_sn varchar(255),
  status varchar(255),
  reason int,
  file_name varchar(255),
  checksum text,
  reported_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS mqtt_flysafe_audit (
  id bigserial PRIMARY KEY,
  gateway_sn varchar(255),
  method varchar(255),
  tid varchar(255),
  bid varchar(255),
  payload text,
  status varchar(255),
  result int,
  reported_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS mqtt_flysafe_license (
  id bigserial PRIMARY KEY,
  gateway_sn varchar(255),
  device_sn varchar(255),
  license_id int,
  name varchar(255),
  license_type int,
  group_id int,
  user_id varchar(255),
  begin_time timestamptz,
  end_time timestamptz,
  user_only boolean,
  enabled boolean,
  device_model_domain int,
  consistence boolean,
  detail text,
  reported_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS mqtt_flysafe_version (
  id bigserial PRIMARY KEY,
  gateway_sn varchar(255),
  device_model_domain int,
  version_hash varchar(255),
  license_count int,
  reported_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS mqtt_hms_alert (
  id bigserial PRIMARY KEY,
  gateway_sn varchar(255),
  code varchar(255),
  level int,
  module int,
  in_the_sky int,
  device_type varchar(255),
  imminent int,
  args varchar(255),
  message_key text,
  message text,
  severity varchar(255),
  escalated boolean,
  status varchar(255),
  reported_at timestamptz,
  cleared_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS mqtt_log_download_audit (
  id bigserial PRIMARY KEY,
  gateway_sn varchar(255),
  device_sn varchar(255),
  object_key text,
  operator varchar(255),
  remote_ip varchar(255),
  status varchar(255),
  reason text,
  requested_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS mqtt_log_file (
  id bigserial PRIMARY KEY,
  gateway_sn varchar(255),
  device_sn varchar(255),
  module int,
  object_key text,
  fingerprint varchar(255),
  size int,
  progress int,
  status varchar(255),
  completed_at timestamptz,
  expires_at timestamptz,
  tid varchar(255),
  reported_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS mqtt_property_command (
  id bigserial PRIMARY KEY,
  gateway_sn varchar(255),
  topic varchar(255),
  tid varchar(255),
  bid varchar(255),
  payload text,
  status varchar(255),
  retry_count int,
  last_sent_at timestamptz,
  acked_at timestamptz,
  last_result int,
  last_status varchar(255),
  failure_reason text,
  latency_ms bigint,
  sla_status varchar(255),
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS mqtt_property_event (
  id bigserial PRIMARY KEY,
  topic varchar(255),
  message_type text,
  device_sn varchar(255),
  gateway_sn varchar(255),
  tid varchar(255),
  bid varchar(255),
  payload text,
  reported_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS mqtt_rc_snapshot (
  id bigserial PRIMARY KEY,
  device_sn varchar(255),
  gateway_sn varchar(255),
  reported_at timestamptz,
  capacity_percent int,
  latitude double precision,
  longitude double precision,
  height double precision,
  firmware_version varchar(255),
  live_status varchar(255),
  wireless_link varchar(255),
  live_capacity varchar(255),
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS op_log (
  id bigserial PRIMARY KEY,
  operator_id varchar(255),
  action varchar(255),
  target_id varchar(255),
  result text,
  message text,
  remote_ip varchar(255),
  user_agent varchar(255),
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS personnel_pilot (
  id bigserial PRIMARY KEY,
  name varchar(255),
  status varchar(32),
  license_no varchar(255),
  license_type varchar(255),
  license_status varchar(32),
  valid_from timestamptz,
  valid_to timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS personnel_pilot_assignment (
  id bigserial PRIMARY KEY,
  pilot_id bigint,
  task_id bigint,
  device_id bigint,
  start_at timestamptz,
  end_at timestamptz,
  status varchar(32),
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS personnel_pilot_flight_record (
  id bigserial PRIMARY KEY,
  pilot_id bigint,
  task_id bigint,
  device_id bigint,
  route_id bigint,
  start_at timestamptz,
  end_at timestamptz,
  flight_time_minutes int,
  flight_distance_km double precision,
  result varchar(128),
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS plan (
  id bigserial PRIMARY KEY,
  name varchar(255),
  status varchar(32),
  device_id bigint,
  route_id bigint,
  scheduled_at timestamptz,
  schedule_rule text,
  description text,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS plan_approval (
  id bigserial PRIMARY KEY,
  plan_id bigint,
  action varchar(255),
  from_status varchar(32),
  to_status varchar(32),
  reviewer varchar(255),
  reason text,
  reviewed_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS plan_schedule (
  id bigserial PRIMARY KEY,
  plan_id bigint,
  run_at timestamptz,
  window_start timestamptz,
  window_end timestamptz,
  status varchar(255),
  task_id bigint,
  note text,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS profile_message (
  id bigserial PRIMARY KEY,
  title varchar(255),
  content text,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS profile_message_read (
  id bigserial PRIMARY KEY,
  message_id bigint,
  user_id varchar(255),
  read_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS profile_user (
  id bigserial PRIMARY KEY,
  user_id varchar(255),
  name varchar(255),
  email varchar(255),
  phone varchar(255),
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS report_inspection (
  id bigserial PRIMARY KEY,
  task_id bigint,
  device_id bigint,
  title varchar(255),
  summary text,
  metrics text,
  template_code varchar(255),
  signature text,
  file_url text,
  preview_url text,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS route (
  id bigserial PRIMARY KEY,
  name varchar(255),
  type varchar(255),
  project_id varchar(255),
  description text,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS route_simulation (
  id bigserial PRIMARY KEY,
  route_id bigint,
  total_distance double precision,
  total_time double precision,
  battery_usage int,
  risk_score int,
  risk_level varchar(255),
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS route_waypoint (
  id bigserial PRIMARY KEY,
  route_id bigint,
  idx int,
  lat double precision,
  lng double precision,
  altitude double precision,
  speed double precision,
  action varchar(255),
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS system_org (
  id bigserial PRIMARY KEY,
  name varchar(255),
  status varchar(32),
  parent_id bigint,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS system_project (
  id bigserial PRIMARY KEY,
  org_id bigint,
  name varchar(255),
  status varchar(32),
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS system_role (
  id bigserial PRIMARY KEY,
  name varchar(255),
  permissions text,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS system_user_profile (
  id bigserial PRIMARY KEY,
  org_id bigint,
  name varchar(255),
  email varchar(255),
  phone varchar(255),
  status varchar(32),
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS task (
  id bigserial PRIMARY KEY,
  name varchar(255),
  status varchar(32),
  plan_id bigint,
  device_id bigint,
  started_at timestamptz,
  completed_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS task_ai_event (
  id bigserial PRIMARY KEY,
  task_id bigint,
  label varchar(255),
  confidence double precision,
  detected_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS task_command_audit (
  id bigserial PRIMARY KEY,
  task_id bigint,
  command varchar(255),
  note text,
  status varchar(255),
  commanded_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS task_dispatch_audit (
  id bigserial PRIMARY KEY,
  task_id bigint,
  plan_id bigint,
  device_id bigint,
  request_id varchar(255),
  action varchar(255),
  gateway_sn varchar(255),
  mqtt_command_id bigint,
  tid varchar(255),
  bid varchar(255),
  status varchar(255),
  retry_count int,
  payload text,
  response text,
  message text,
  dispatched_at timestamptz,
  acknowledged_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS task_status_audit (
  id bigserial PRIMARY KEY,
  task_id bigint,
  action varchar(255),
  before_status varchar(255),
  after_status varchar(255),
  operator varchar(255),
  source varchar(255),
  reason text,
  message text,
  reported_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS task_status_report (
  id bigserial PRIMARY KEY,
  task_id bigint,
  source varchar(255),
  source_status varchar(255),
  mapped_status varchar(255),
  stage varchar(255),
  message text,
  reported_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS task_stream_heartbeat (
  id bigserial PRIMARY KEY,
  task_id bigint,
  stream_type varchar(255),
  latency_ms int,
  stutter boolean,
  recorded_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS telemetry_record (
  id bigserial PRIMARY KEY,
  task_id bigint,
  device_id bigint,
  latitude double precision,
  longitude double precision,
  altitude double precision,
  battery_level int,
  recorded_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

INSERT INTO fleet_dock (id, name, code, status, vendor_id, location, description)
VALUES
  (1, '一号机坪', 'DOCK-001', 'ONLINE', NULL, '华东测试场 A 区', '首页演示机坪')
ON CONFLICT (id) DO NOTHING;

INSERT INTO fleet_device (id, serial_number, name, status, battery_level, health_status, last_seen_at)
VALUES
  (1, 'UAV-001', '巡检一号机', 'ONLINE', 78, 'NORMAL', now() - interval '5 minutes'),
  (2, 'UAV-002', '巡检二号机', 'ONLINE', 64, 'NORMAL', now() - interval '8 minutes'),
  (3, 'UAV-003', '应急保障机', 'MAINTENANCE', 41, 'CHECK_REQUIRED', now() - interval '25 minutes')
ON CONFLICT (id) DO NOTHING;

INSERT INTO personnel_pilot (id, name, status, license_no, license_type, license_status, valid_from, valid_to)
VALUES
  (1, '张航', 'ASSIGNED', 'PILOT-001', 'AOPA', 'VALID', now() - interval '300 days', now() + interval '365 days'),
  (2, '李巡', 'ASSIGNED', 'PILOT-002', 'AOPA', 'VALID', now() - interval '220 days', now() + interval '300 days'),
  (3, '王越', 'AVAILABLE', 'PILOT-003', 'AOPA', 'VALID', now() - interval '180 days', now() + interval '260 days')
ON CONFLICT (id) DO NOTHING;

INSERT INTO plan (id, name, status, created_at, updated_at)
VALUES
  (1, '园区日常巡检计划', 'SUBMITTED', now() - interval '3 days', now() - interval '1 day'),
  (2, '输电线路专项巡检', 'APPROVED', now() - interval '10 days', now() - interval '2 days')
ON CONFLICT (id) DO NOTHING;

INSERT INTO task (id, name, status, plan_id, device_id, started_at, completed_at, created_at, updated_at)
VALUES
  (1, '园区东区早班巡检', 'RUNNING', 1, 1, now() - interval '90 minutes', NULL, now() - interval '2 hours', now() - interval '5 minutes'),
  (2, '输电线路北段复核', 'COMPLETED', 2, 2, now() - interval '1 day 3 hours', now() - interval '1 day 2 hours', now() - interval '1 day 4 hours', now() - interval '1 day 2 hours'),
  (3, '机坪联调测试任务', 'COMPLETED', 2, 1, now() - interval '2 days 5 hours', now() - interval '2 days 4 hours', now() - interval '2 days 6 hours', now() - interval '2 days 4 hours')
ON CONFLICT (id) DO NOTHING;

INSERT INTO personnel_pilot_assignment (id, pilot_id, task_id, device_id, start_at, end_at, status, created_at, updated_at)
VALUES
  (1, 1, 1, 1, now() - interval '90 minutes', NULL, 'ASSIGNED', now() - interval '90 minutes', now() - interval '5 minutes'),
  (2, 2, 2, 2, now() - interval '1 day 3 hours', now() - interval '1 day 2 hours', 'COMPLETED', now() - interval '1 day 3 hours', now() - interval '1 day 2 hours')
ON CONFLICT (id) DO NOTHING;

INSERT INTO telemetry_record (id, task_id, device_id, latitude, longitude, altitude, battery_level, recorded_at, created_at, updated_at)
VALUES
  (1, 1, 1, 31.2304, 121.4737, 88.5, 82, now() - interval '35 minutes', now() - interval '35 minutes', now() - interval '35 minutes'),
  (2, 1, 1, 31.2311, 121.4746, 92.0, 80, now() - interval '25 minutes', now() - interval '25 minutes', now() - interval '25 minutes'),
  (3, 1, 1, 31.2320, 121.4758, 96.2, 78, now() - interval '5 minutes', now() - interval '5 minutes', now() - interval '5 minutes'),
  (4, 2, 2, 31.2268, 121.4695, 75.2, 70, now() - interval '1 day 2 hours 45 minutes', now() - interval '1 day 2 hours 45 minutes', now() - interval '1 day 2 hours 45 minutes'),
  (5, 2, 2, 31.2276, 121.4704, 79.8, 68, now() - interval '1 day 2 hours 25 minutes', now() - interval '1 day 2 hours 25 minutes', now() - interval '1 day 2 hours 25 minutes'),
  (6, 2, 2, 31.2284, 121.4712, 81.1, 64, now() - interval '1 day 2 hours 5 minutes', now() - interval '1 day 2 hours 5 minutes', now() - interval '1 day 2 hours 5 minutes')
ON CONFLICT (id) DO NOTHING;

INSERT INTO fleet_issue (id, target_type, target_id, title, level, status, description, reported_at, created_at, updated_at)
VALUES
  (1, 'DEVICE', 3, '应急保障机电池健康异常', 'warning', 'OPEN', '检测到电池健康状态异常，请安排维护。', now() - interval '20 minutes', now() - interval '20 minutes', now() - interval '20 minutes'),
  (2, 'DOCK', 1, '机坪网络抖动告警', 'critical', 'OPEN', '机坪与云端链路存在短时抖动。', now() - interval '50 minutes', now() - interval '50 minutes', now() - interval '50 minutes')
ON CONFLICT (id) DO NOTHING;

INSERT INTO mqtt_hms_alert (id, gateway_sn, code, level, module, in_the_sky, device_type, imminent, args, message_key, message, severity, escalated, status, reported_at, cleared_at, created_at, updated_at)
VALUES
  (1, 'DOCK-001', 'HMS-LOW-BAT', 2, 10, 0, 'dock', 0, '{}', 'dock.low.battery', '机坪侧检测到低电量提醒', 'warning', false, 'OPEN', now() - interval '10 minutes', NULL, now() - interval '10 minutes', now() - interval '10 minutes')
ON CONFLICT (id) DO NOTHING;

INSERT INTO fleet_device (id, serial_number, name, status, battery_level, health_status, last_seen_at)
VALUES
  (4, 'UAV-004', '园区夜航机', 'ONLINE', 86, 'NORMAL', now() - interval '3 minutes'),
  (5, 'UAV-005', '通道备勤机', 'OFFLINE', 58, 'MAINTENANCE_REQUIRED', now() - interval '6 hours')
ON CONFLICT (id) DO NOTHING;

INSERT INTO system_org (id, name, status, parent_id, created_at, updated_at)
VALUES
  (1, '华东运营中心', 'ENABLED', NULL, now() - interval '120 days', now() - interval '2 days'),
  (2, '浦东示范园区', 'ENABLED', 1, now() - interval '90 days', now() - interval '1 day'),
  (3, '临港保电片区', 'ENABLED', 1, now() - interval '80 days', now() - interval '3 days')
ON CONFLICT (id) DO NOTHING;

INSERT INTO system_project (id, org_id, name, status, created_at, updated_at)
VALUES
  (1, 2, '浦东园区常态巡检项目', 'ACTIVE', now() - interval '70 days', now() - interval '1 day'),
  (2, 3, '临港输电通道保电项目', 'ACTIVE', now() - interval '65 days', now() - interval '2 days'),
  (3, 2, '综合应急演练项目', 'ACTIVE', now() - interval '40 days', now() - interval '6 hours')
ON CONFLICT (id) DO NOTHING;

INSERT INTO route (id, name, type, project_id, description, created_at, updated_at)
VALUES
  (1, '园区东区网格航线', 'GRID', '1', '覆盖研发楼、仓储区与东侧围界。', now() - interval '30 days', now() - interval '2 days'),
  (2, '输电北段廊道航线', 'CORRIDOR', '2', '用于输电塔与通道复核巡查。', now() - interval '28 days', now() - interval '1 day'),
  (3, '园区夜航抽检航线', 'GRID', '1', '面向夜间照明与围栏入侵抽检。', now() - interval '18 days', now() - interval '8 hours'),
  (4, '应急演练拉动航线', 'MANUAL', '3', '联动机坪、道路与集结点的演练航线。', now() - interval '15 days', now() - interval '5 hours')
ON CONFLICT (id) DO NOTHING;

INSERT INTO route_waypoint (id, route_id, idx, lat, lng, altitude, speed, action, created_at, updated_at)
VALUES
  (11, 1, 1, 31.2300, 121.4728, 85, 8, 'TAKE_PHOTO', now() - interval '25 days', now() - interval '25 days'),
  (12, 1, 2, 31.2310, 121.4740, 90, 9, 'TAKE_PHOTO', now() - interval '25 days', now() - interval '25 days'),
  (13, 1, 3, 31.2321, 121.4753, 92, 8, 'HOVER', now() - interval '25 days', now() - interval '25 days'),
  (14, 2, 1, 31.2259, 121.4689, 72, 10, 'VIDEO_START', now() - interval '20 days', now() - interval '20 days'),
  (15, 2, 2, 31.2272, 121.4701, 78, 11, 'TAKE_PHOTO', now() - interval '20 days', now() - interval '20 days'),
  (16, 2, 3, 31.2288, 121.4719, 81, 10, 'VIDEO_STOP', now() - interval '20 days', now() - interval '20 days'),
  (17, 3, 1, 31.2293, 121.4711, 88, 7, 'TAKE_PHOTO', now() - interval '12 days', now() - interval '12 days'),
  (18, 3, 2, 31.2302, 121.4722, 91, 7, 'HOVER', now() - interval '12 days', now() - interval '12 days'),
  (19, 4, 1, 31.2332, 121.4768, 83, 8, 'VIDEO_START', now() - interval '7 days', now() - interval '7 days'),
  (20, 4, 2, 31.2340, 121.4776, 86, 8, 'RETURN_HOME', now() - interval '7 days', now() - interval '7 days')
ON CONFLICT (id) DO NOTHING;

INSERT INTO plan (id, name, status, device_id, route_id, scheduled_at, schedule_rule, description, created_at, updated_at)
VALUES
  (11, '园区常态网格巡检计划', 'SUBMITTED', 1, 1, now() + interval '2 hours', '0 0/30 8-18 * * ?', '按半小时轮巡园区东区重点点位。', now() - interval '6 days', now() - interval '2 hours'),
  (12, '输电廊道复核计划', 'APPROVED', 2, 2, now() + interval '1 day', '0 0 9 * * ?', '按日计划复核北段输电通道。', now() - interval '10 days', now() - interval '1 day'),
  (13, '园区夜航抽检计划', 'SUBMITTED', 4, 3, now() + interval '6 hours', '0 0 20 * * ?', '用于夜间照明、围界与道路抽检。', now() - interval '4 days', now() - interval '6 hours'),
  (14, '综合应急演练保障计划', 'APPROVED', 3, 4, now() + interval '2 days', '0 30 10 * * ?', '保障综合应急演练飞行联动。', now() - interval '7 days', now() - interval '5 hours')
ON CONFLICT (id) DO NOTHING;

INSERT INTO task (id, name, status, plan_id, device_id, started_at, completed_at, created_at, updated_at)
VALUES
  (11, '园区上午网格巡检', 'COMPLETED', 11, 1, now() - interval '9 days 3 hours', now() - interval '9 days 2 hours 12 minutes', now() - interval '9 days 3 hours 20 minutes', now() - interval '9 days 2 hours 12 minutes'),
  (12, '输电北段例行巡检', 'COMPLETED', 12, 2, now() - interval '8 days 4 hours', now() - interval '8 days 3 hours 8 minutes', now() - interval '8 days 4 hours 20 minutes', now() - interval '8 days 3 hours 8 minutes'),
  (13, '园区夜航照明抽检', 'COMPLETED', 13, 4, now() - interval '7 days 2 hours', now() - interval '7 days 70 minutes', now() - interval '7 days 2 hours 15 minutes', now() - interval '7 days 70 minutes'),
  (14, '临港输电通道雨后复勘', 'COMPLETED', 12, 2, now() - interval '6 days 3 hours', now() - interval '6 days 2 hours 18 minutes', now() - interval '6 days 3 hours 25 minutes', now() - interval '6 days 2 hours 18 minutes'),
  (15, '应急演练拉动飞行', 'FAILED', 14, 3, now() - interval '5 days 5 hours', now() - interval '5 days 4 hours 20 minutes', now() - interval '5 days 5 hours 20 minutes', now() - interval '5 days 4 hours 20 minutes'),
  (16, '园区道路午间复巡', 'COMPLETED', 11, 2, now() - interval '4 days 3 hours', now() - interval '4 days 2 hours 15 minutes', now() - interval '4 days 3 hours 20 minutes', now() - interval '4 days 2 hours 15 minutes'),
  (17, '园区围界夜巡', 'COMPLETED', 13, 4, now() - interval '3 days 2 hours', now() - interval '3 days 65 minutes', now() - interval '3 days 2 hours 10 minutes', now() - interval '3 days 65 minutes'),
  (18, '应急保障待命巡检', 'SUSPENDED', 14, 3, now() - interval '12 hours', NULL, now() - interval '13 hours', now() - interval '30 minutes'),
  (19, '园区东区早班巡检加密批次', 'RUNNING', 11, 1, now() - interval '95 minutes', NULL, now() - interval '110 minutes', now() - interval '6 minutes')
ON CONFLICT (id) DO NOTHING;

INSERT INTO personnel_pilot_assignment (id, pilot_id, task_id, device_id, start_at, end_at, status, created_at, updated_at)
VALUES
  (11, 1, 11, 1, now() - interval '9 days 3 hours', now() - interval '9 days 2 hours 12 minutes', 'COMPLETED', now() - interval '9 days 3 hours', now() - interval '9 days 2 hours 12 minutes'),
  (12, 2, 12, 2, now() - interval '8 days 4 hours', now() - interval '8 days 3 hours 8 minutes', 'COMPLETED', now() - interval '8 days 4 hours', now() - interval '8 days 3 hours 8 minutes'),
  (13, 1, 13, 4, now() - interval '7 days 2 hours', now() - interval '7 days 70 minutes', 'COMPLETED', now() - interval '7 days 2 hours', now() - interval '7 days 70 minutes'),
  (14, 2, 14, 2, now() - interval '6 days 3 hours', now() - interval '6 days 2 hours 18 minutes', 'COMPLETED', now() - interval '6 days 3 hours', now() - interval '6 days 2 hours 18 minutes'),
  (15, 3, 15, 3, now() - interval '5 days 5 hours', now() - interval '5 days 4 hours 20 minutes', 'COMPLETED', now() - interval '5 days 5 hours', now() - interval '5 days 4 hours 20 minutes'),
  (16, 2, 16, 2, now() - interval '4 days 3 hours', now() - interval '4 days 2 hours 15 minutes', 'COMPLETED', now() - interval '4 days 3 hours', now() - interval '4 days 2 hours 15 minutes'),
  (17, 1, 17, 4, now() - interval '3 days 2 hours', now() - interval '3 days 65 minutes', 'COMPLETED', now() - interval '3 days 2 hours', now() - interval '3 days 65 minutes'),
  (18, 3, 18, 3, now() - interval '12 hours', NULL, 'ASSIGNED', now() - interval '12 hours', now() - interval '30 minutes'),
  (19, 1, 19, 1, now() - interval '95 minutes', NULL, 'ASSIGNED', now() - interval '95 minutes', now() - interval '6 minutes')
ON CONFLICT (id) DO NOTHING;

INSERT INTO telemetry_record (id, task_id, device_id, latitude, longitude, altitude, battery_level, recorded_at, created_at, updated_at)
VALUES
  (11, 11, 1, 31.2298, 121.4729, 84.0, 83, now() - interval '9 days 2 hours 45 minutes', now() - interval '9 days 2 hours 45 minutes', now() - interval '9 days 2 hours 45 minutes'),
  (12, 11, 1, 31.2307, 121.4738, 86.8, 79, now() - interval '9 days 2 hours 30 minutes', now() - interval '9 days 2 hours 30 minutes', now() - interval '9 days 2 hours 30 minutes'),
  (13, 11, 1, 31.2315, 121.4747, 89.4, 75, now() - interval '9 days 2 hours 12 minutes', now() - interval '9 days 2 hours 12 minutes', now() - interval '9 days 2 hours 12 minutes'),
  (14, 12, 2, 31.2257, 121.4682, 73.3, 74, now() - interval '8 days 3 hours 52 minutes', now() - interval '8 days 3 hours 52 minutes', now() - interval '8 days 3 hours 52 minutes'),
  (15, 12, 2, 31.2266, 121.4691, 76.2, 70, now() - interval '8 days 3 hours 30 minutes', now() - interval '8 days 3 hours 30 minutes', now() - interval '8 days 3 hours 30 minutes'),
  (16, 12, 2, 31.2274, 121.4698, 78.6, 66, now() - interval '8 days 3 hours 8 minutes', now() - interval '8 days 3 hours 8 minutes', now() - interval '8 days 3 hours 8 minutes'),
  (17, 13, 4, 31.2292, 121.4715, 82.6, 88, now() - interval '7 days 95 minutes', now() - interval '7 days 95 minutes', now() - interval '7 days 95 minutes'),
  (18, 13, 4, 31.2300, 121.4724, 85.1, 84, now() - interval '7 days 80 minutes', now() - interval '7 days 80 minutes', now() - interval '7 days 80 minutes'),
  (19, 13, 4, 31.2309, 121.4733, 87.0, 80, now() - interval '7 days 70 minutes', now() - interval '7 days 70 minutes', now() - interval '7 days 70 minutes'),
  (20, 14, 2, 31.2269, 121.4699, 77.1, 72, now() - interval '6 days 2 hours 52 minutes', now() - interval '6 days 2 hours 52 minutes', now() - interval '6 days 2 hours 52 minutes'),
  (21, 14, 2, 31.2278, 121.4707, 79.2, 68, now() - interval '6 days 2 hours 38 minutes', now() - interval '6 days 2 hours 38 minutes', now() - interval '6 days 2 hours 38 minutes'),
  (22, 14, 2, 31.2286, 121.4716, 81.0, 64, now() - interval '6 days 2 hours 18 minutes', now() - interval '6 days 2 hours 18 minutes', now() - interval '6 days 2 hours 18 minutes'),
  (23, 15, 3, 31.2331, 121.4765, 80.4, 45, now() - interval '5 days 4 hours 55 minutes', now() - interval '5 days 4 hours 55 minutes', now() - interval '5 days 4 hours 55 minutes'),
  (24, 15, 3, 31.2338, 121.4772, 82.1, 41, now() - interval '5 days 4 hours 38 minutes', now() - interval '5 days 4 hours 38 minutes', now() - interval '5 days 4 hours 38 minutes'),
  (25, 16, 2, 31.2281, 121.4708, 77.5, 71, now() - interval '4 days 2 hours 50 minutes', now() - interval '4 days 2 hours 50 minutes', now() - interval '4 days 2 hours 50 minutes'),
  (26, 16, 2, 31.2289, 121.4716, 79.7, 67, now() - interval '4 days 2 hours 32 minutes', now() - interval '4 days 2 hours 32 minutes', now() - interval '4 days 2 hours 32 minutes'),
  (27, 16, 2, 31.2297, 121.4722, 81.3, 63, now() - interval '4 days 2 hours 15 minutes', now() - interval '4 days 2 hours 15 minutes', now() - interval '4 days 2 hours 15 minutes'),
  (28, 17, 4, 31.2294, 121.4719, 84.5, 84, now() - interval '3 days 90 minutes', now() - interval '3 days 90 minutes', now() - interval '3 days 90 minutes'),
  (29, 17, 4, 31.2301, 121.4728, 86.1, 80, now() - interval '3 days 78 minutes', now() - interval '3 days 78 minutes', now() - interval '3 days 78 minutes'),
  (30, 17, 4, 31.2310, 121.4737, 88.4, 76, now() - interval '3 days 65 minutes', now() - interval '3 days 65 minutes', now() - interval '3 days 65 minutes'),
  (31, 18, 3, 31.2341, 121.4779, 79.8, 38, now() - interval '45 minutes', now() - interval '45 minutes', now() - interval '45 minutes'),
  (32, 18, 3, 31.2346, 121.4786, 81.4, 35, now() - interval '20 minutes', now() - interval '20 minutes', now() - interval '20 minutes'),
  (33, 19, 1, 31.2312, 121.4742, 90.6, 81, now() - interval '28 minutes', now() - interval '28 minutes', now() - interval '28 minutes'),
  (34, 19, 1, 31.2318, 121.4750, 93.2, 79, now() - interval '14 minutes', now() - interval '14 minutes', now() - interval '14 minutes'),
  (35, 19, 1, 31.2326, 121.4759, 95.5, 77, now() - interval '6 minutes', now() - interval '6 minutes', now() - interval '6 minutes')
ON CONFLICT (id) DO NOTHING;

INSERT INTO fleet_issue (id, target_type, target_id, title, level, status, description, reported_at, created_at, updated_at)
VALUES
  (11, 'DEVICE', 2, '输电巡检二号机云台温度偏高', 'warning', 'OPEN', '连续巡检后云台温度升高，请安排冷却复检。', now() - interval '4 hours', now() - interval '4 hours', now() - interval '4 hours'),
  (12, 'DEVICE', 4, '园区夜航机补光联动异常', 'info', 'CLOSED', '夜航补光曾短时异常，已恢复。', now() - interval '3 days 40 minutes', now() - interval '3 days 40 minutes', now() - interval '3 days 30 minutes'),
  (13, 'DEVICE', 3, '应急演练任务中断', 'critical', 'OPEN', '演练期间检测到链路中断，任务提前结束。', now() - interval '5 days 4 hours 18 minutes', now() - interval '5 days 4 hours 18 minutes', now() - interval '5 days 4 hours 18 minutes'),
  (14, 'DEVICE', 5, '通道备勤机离线超时', 'warning', 'OPEN', '设备离线超过 6 小时，请检查供电与通信模块。', now() - interval '2 hours', now() - interval '2 hours', now() - interval '2 hours')
ON CONFLICT (id) DO NOTHING;

INSERT INTO report_inspection (id, task_id, device_id, title, summary, metrics, template_code, signature, file_url, preview_url, created_at, updated_at)
VALUES
  (11, 12, 2, '输电线路北段复核报告', '已完成北段输电线路复核，未发现新增异物挂线。', '{"flightTime":52,"flightDistance":2.86,"alerts":1}', 'inspection-default', 'SIG-REPORT-011', '/demo/reports/inspection-11.pdf', '/demo/reports/inspection-11.png', now() - interval '8 days', now() - interval '8 days'),
  (12, 13, 4, '园区夜航抽检报告', '夜航抽检覆盖围界与主干道，照明整体正常。', '{"flightTime":50,"flightDistance":2.41,"alerts":0}', 'inspection-night', 'SIG-REPORT-012', '/demo/reports/inspection-12.pdf', '/demo/reports/inspection-12.png', now() - interval '7 days', now() - interval '7 days'),
  (13, 16, 2, '园区道路午间复巡报告', '午间复巡发现一处施工围挡占道，已推送工单。', '{"flightTime":45,"flightDistance":2.76,"alerts":1}', 'inspection-default', 'SIG-REPORT-013', '/demo/reports/inspection-13.pdf', '/demo/reports/inspection-13.png', now() - interval '4 days', now() - interval '4 days')
ON CONFLICT (id) DO NOTHING;

INSERT INTO mqtt_hms_alert (id, gateway_sn, code, level, module, in_the_sky, device_type, imminent, args, message_key, message, severity, escalated, status, reported_at, cleared_at, created_at, updated_at)
VALUES
  (11, 'DOCK-001', 'HMS-NET-JITTER', 3, 14, 0, 'dock', 1, '{}', 'dock.net.jitter', '机坪网络链路出现明显抖动', 'critical', true, 'OPEN', now() - interval '45 minutes', NULL, now() - interval '45 minutes', now() - interval '45 minutes'),
  (12, 'DOCK-001', 'HMS-GIMBAL-TEMP', 2, 21, 1, 'aircraft', 0, '{}', 'aircraft.gimbal.temp', '飞行器云台温度偏高，请注意冷却', 'warning', false, 'OPEN', now() - interval '4 hours', NULL, now() - interval '4 hours', now() - interval '4 hours')
ON CONFLICT (id) DO NOTHING;

UPDATE plan
SET device_id = CASE id
    WHEN 1 THEN 1
    WHEN 2 THEN 2
    ELSE device_id
  END,
  route_id = CASE id
    WHEN 1 THEN 1
    WHEN 2 THEN 2
    ELSE route_id
  END,
  description = CASE id
    WHEN 1 THEN COALESCE(description, '首页与统计页演示用的园区巡检计划。')
    WHEN 2 THEN COALESCE(description, '报表与异常排行演示用的输电通道计划。')
    ELSE description
  END,
  updated_at = now()
WHERE id IN (1, 2);

INSERT INTO fleet_device_asset (
  id,
  gateway_sn,
  device_sn,
  device_role,
  domain,
  product_type,
  product_sub_type,
  channel_index,
  thing_version,
  device_secret,
  nonce,
  last_seen_at,
  created_at,
  updated_at
)
VALUES
  (11, 'DOCK-001', 'UAV-001', 'aircraft', 'patrol', 1, 1, '0', 'v1', 'demo-secret-uav-001', 'nonce-uav-001', now() - interval '5 minutes', now() - interval '20 days', now()),
  (12, 'DOCK-001', 'UAV-002', 'aircraft', 'patrol', 1, 1, '0', 'v1', 'demo-secret-uav-002', 'nonce-uav-002', now() - interval '8 minutes', now() - interval '20 days', now()),
  (13, 'DOCK-001', 'UAV-003', 'aircraft', 'emergency', 1, 2, '0', 'v1', 'demo-secret-uav-003', 'nonce-uav-003', now() - interval '25 minutes', now() - interval '18 days', now()),
  (14, 'DOCK-001', 'UAV-004', 'aircraft', 'night-patrol', 1, 3, '0', 'v1', 'demo-secret-uav-004', 'nonce-uav-004', now() - interval '3 minutes', now() - interval '12 days', now()),
  (15, 'DOCK-001', 'UAV-005', 'aircraft', 'backup', 1, 4, '0', 'v1', 'demo-secret-uav-005', 'nonce-uav-005', now() - interval '6 hours', now() - interval '12 days', now())
ON CONFLICT (id) DO NOTHING;

-- 将所有有种子数据的序列重置到已有最大值之后，避免自增主键冲突
SELECT setval('fleet_dock_id_seq', (SELECT COALESCE(MAX(id), 1) FROM fleet_dock));
SELECT setval('fleet_device_id_seq', (SELECT COALESCE(MAX(id), 1) FROM fleet_device));
SELECT setval('fleet_device_asset_id_seq', (SELECT COALESCE(MAX(id), 1) FROM fleet_device_asset));
SELECT setval('fleet_issue_id_seq', (SELECT COALESCE(MAX(id), 1) FROM fleet_issue));
SELECT setval('personnel_pilot_id_seq', (SELECT COALESCE(MAX(id), 1) FROM personnel_pilot));
SELECT setval('personnel_pilot_assignment_id_seq', (SELECT COALESCE(MAX(id), 1) FROM personnel_pilot_assignment));
SELECT setval('plan_id_seq', (SELECT COALESCE(MAX(id), 1) FROM plan));
SELECT setval('task_id_seq', (SELECT COALESCE(MAX(id), 1) FROM task));
SELECT setval('route_id_seq', (SELECT COALESCE(MAX(id), 1) FROM route));
SELECT setval('route_waypoint_id_seq', (SELECT COALESCE(MAX(id), 1) FROM route_waypoint));
SELECT setval('system_org_id_seq', (SELECT COALESCE(MAX(id), 1) FROM system_org));
SELECT setval('system_project_id_seq', (SELECT COALESCE(MAX(id), 1) FROM system_project));
SELECT setval('mqtt_hms_alert_id_seq', (SELECT COALESCE(MAX(id), 1) FROM mqtt_hms_alert));
SELECT setval('telemetry_record_id_seq', (SELECT COALESCE(MAX(id), 1) FROM telemetry_record));
SELECT setval('report_inspection_id_seq', (SELECT COALESCE(MAX(id), 1) FROM report_inspection));

