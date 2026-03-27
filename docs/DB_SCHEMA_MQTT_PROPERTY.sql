-- Tables for MQTT property ingestion (PostgreSQL)
-- Note: This file is for reference only. Do not execute automatically.

CREATE TABLE IF NOT EXISTS mqtt_property_event (
  id bigserial PRIMARY KEY,
  topic varchar(255) NOT NULL,
  message_type varchar(64),
  device_sn varchar(64),
  gateway_sn varchar(64),
  tid varchar(64),
  bid varchar(64),
  payload text,
  reported_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_mqtt_event_device ON mqtt_property_event(device_sn);
CREATE INDEX IF NOT EXISTS idx_mqtt_event_gateway ON mqtt_property_event(gateway_sn);
CREATE INDEX IF NOT EXISTS idx_mqtt_event_type ON mqtt_property_event(message_type);
CREATE INDEX IF NOT EXISTS idx_mqtt_event_reported ON mqtt_property_event(reported_at DESC);

CREATE TABLE IF NOT EXISTS mqtt_property_command (
  id bigserial PRIMARY KEY,
  gateway_sn varchar(64) NOT NULL,
  topic varchar(255) NOT NULL,
  tid varchar(64),
  bid varchar(64),
  payload text,
  status varchar(32),
  retry_count int DEFAULT 0,
  last_sent_at timestamptz,
  acked_at timestamptz,
  last_result int,
  last_status varchar(64),
  failure_reason text,
  latency_ms bigint,
  sla_status varchar(32),
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_mqtt_cmd_gateway ON mqtt_property_command(gateway_sn);
CREATE INDEX IF NOT EXISTS idx_mqtt_cmd_status ON mqtt_property_command(status);
CREATE INDEX IF NOT EXISTS idx_mqtt_cmd_sent ON mqtt_property_command(last_sent_at DESC);

CREATE TABLE IF NOT EXISTS mqtt_aircraft_snapshot (
  id bigserial PRIMARY KEY,
  device_sn varchar(64),
  gateway_sn varchar(64),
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
  track_id varchar(64),
  firmware_version varchar(64),
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_aircraft_snapshot_device ON mqtt_aircraft_snapshot(device_sn);
CREATE INDEX IF NOT EXISTS idx_aircraft_snapshot_gateway ON mqtt_aircraft_snapshot(gateway_sn);
CREATE INDEX IF NOT EXISTS idx_aircraft_snapshot_reported ON mqtt_aircraft_snapshot(reported_at DESC);

CREATE TABLE IF NOT EXISTS mqtt_rc_snapshot (
  id bigserial PRIMARY KEY,
  device_sn varchar(64),
  gateway_sn varchar(64),
  reported_at timestamptz,
  capacity_percent int,
  latitude double precision,
  longitude double precision,
  height double precision,
  firmware_version varchar(64),
  live_status text,
  wireless_link text,
  live_capacity text,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_rc_snapshot_device ON mqtt_rc_snapshot(device_sn);
CREATE INDEX IF NOT EXISTS idx_rc_snapshot_gateway ON mqtt_rc_snapshot(gateway_sn);
CREATE INDEX IF NOT EXISTS idx_rc_snapshot_reported ON mqtt_rc_snapshot(reported_at DESC);

CREATE TABLE IF NOT EXISTS mqtt_dock_config (
  id bigserial PRIMARY KEY,
  gateway_sn varchar(64),
  app_id varchar(64),
  app_key varchar(128),
  app_license varchar(128),
  ntp_server_host varchar(255),
  ntp_server_port int,
  ntp_fallback_used boolean,
  reported_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_dock_config_gateway ON mqtt_dock_config(gateway_sn);
CREATE INDEX IF NOT EXISTS idx_dock_config_reported ON mqtt_dock_config(reported_at DESC);

CREATE TABLE IF NOT EXISTS mqtt_dock_command_event (
  id bigserial PRIMARY KEY,
  gateway_sn varchar(64),
  method varchar(64),
  tid varchar(64),
  bid varchar(64),
  result int,
  status varchar(64),
  progress_percent int,
  step_key varchar(64),
  output text,
  reported_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_dock_cmd_event_gateway ON mqtt_dock_command_event(gateway_sn);
CREATE INDEX IF NOT EXISTS idx_dock_cmd_event_method ON mqtt_dock_command_event(method);
CREATE INDEX IF NOT EXISTS idx_dock_cmd_event_reported ON mqtt_dock_command_event(reported_at DESC);

CREATE TABLE IF NOT EXISTS mqtt_flysafe_license (
  id bigserial PRIMARY KEY,
  gateway_sn varchar(64),
  device_sn varchar(64),
  license_id int,
  name varchar(255),
  license_type int,
  group_id int,
  user_id varchar(128),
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
CREATE UNIQUE INDEX IF NOT EXISTS uk_flysafe_license ON mqtt_flysafe_license(gateway_sn, license_id, device_model_domain);
CREATE INDEX IF NOT EXISTS idx_flysafe_license_device ON mqtt_flysafe_license(device_sn);
CREATE INDEX IF NOT EXISTS idx_flysafe_license_reported ON mqtt_flysafe_license(reported_at DESC);

CREATE TABLE IF NOT EXISTS mqtt_flysafe_audit (
  id bigserial PRIMARY KEY,
  gateway_sn varchar(64),
  method varchar(64),
  tid varchar(64),
  bid varchar(64),
  payload text,
  status varchar(32),
  result int,
  reported_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_flysafe_audit_gateway ON mqtt_flysafe_audit(gateway_sn);
CREATE INDEX IF NOT EXISTS idx_flysafe_audit_tid ON mqtt_flysafe_audit(tid);
CREATE INDEX IF NOT EXISTS idx_flysafe_audit_reported ON mqtt_flysafe_audit(reported_at DESC);

CREATE TABLE IF NOT EXISTS mqtt_flysafe_version (
  id bigserial PRIMARY KEY,
  gateway_sn varchar(64),
  device_model_domain int,
  version_hash varchar(128),
  license_count int,
  reported_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);
CREATE UNIQUE INDEX IF NOT EXISTS uk_flysafe_version ON mqtt_flysafe_version(gateway_sn, device_model_domain);
CREATE INDEX IF NOT EXISTS idx_flysafe_version_reported ON mqtt_flysafe_version(reported_at DESC);

CREATE TABLE IF NOT EXISTS mqtt_airsense_event (
  id bigserial PRIMARY KEY,
  gateway_sn varchar(64),
  icao varchar(32),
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
CREATE INDEX IF NOT EXISTS idx_airsense_event_gateway ON mqtt_airsense_event(gateway_sn);
CREATE INDEX IF NOT EXISTS idx_airsense_event_icao ON mqtt_airsense_event(icao);
CREATE INDEX IF NOT EXISTS idx_airsense_event_reported ON mqtt_airsense_event(reported_at DESC);

CREATE TABLE IF NOT EXISTS mqtt_hms_alert (
  id bigserial PRIMARY KEY,
  gateway_sn varchar(64),
  code varchar(64),
  level int,
  module int,
  in_the_sky int,
  device_type varchar(64),
  imminent int,
  args text,
  message_key varchar(128),
  message text,
  severity varchar(16),
  escalated boolean,
  status varchar(32),
  reported_at timestamptz,
  cleared_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_hms_alert_gateway ON mqtt_hms_alert(gateway_sn);
CREATE INDEX IF NOT EXISTS idx_hms_alert_code ON mqtt_hms_alert(code);
CREATE INDEX IF NOT EXISTS idx_hms_alert_status ON mqtt_hms_alert(status);
CREATE INDEX IF NOT EXISTS idx_hms_alert_reported ON mqtt_hms_alert(reported_at DESC);

CREATE TABLE IF NOT EXISTS mqtt_flight_area_file (
  id bigserial PRIMARY KEY,
  gateway_sn varchar(64),
  name varchar(255),
  checksum varchar(128),
  url text,
  size int,
  valid boolean,
  status varchar(32),
  version_hash varchar(128),
  reported_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);
CREATE UNIQUE INDEX IF NOT EXISTS uk_flight_area_file ON mqtt_flight_area_file(gateway_sn, checksum);
CREATE INDEX IF NOT EXISTS idx_flight_area_file_name ON mqtt_flight_area_file(name);
CREATE INDEX IF NOT EXISTS idx_flight_area_file_reported ON mqtt_flight_area_file(reported_at DESC);

CREATE TABLE IF NOT EXISTS mqtt_flight_area_sync (
  id bigserial PRIMARY KEY,
  gateway_sn varchar(64),
  status varchar(32),
  reason int,
  file_name varchar(255),
  checksum varchar(128),
  reported_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_flight_area_sync_gateway ON mqtt_flight_area_sync(gateway_sn);
CREATE INDEX IF NOT EXISTS idx_flight_area_sync_reported ON mqtt_flight_area_sync(reported_at DESC);

CREATE TABLE IF NOT EXISTS mqtt_flight_area_drone_location (
  id bigserial PRIMARY KEY,
  gateway_sn varchar(64),
  area_id varchar(128),
  area_distance double precision,
  is_in_area boolean,
  reported_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_flight_area_location_gateway ON mqtt_flight_area_drone_location(gateway_sn);
CREATE INDEX IF NOT EXISTS idx_flight_area_location_area ON mqtt_flight_area_drone_location(area_id);
CREATE INDEX IF NOT EXISTS idx_flight_area_location_reported ON mqtt_flight_area_drone_location(reported_at DESC);

CREATE TABLE IF NOT EXISTS mqtt_debug_audit (
  id bigserial PRIMARY KEY,
  gateway_sn varchar(64),
  method varchar(64),
  tid varchar(64),
  bid varchar(64),
  operator varchar(64),
  payload text,
  status varchar(32),
  result int,
  reported_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_debug_audit_gateway ON mqtt_debug_audit(gateway_sn);
CREATE INDEX IF NOT EXISTS idx_debug_audit_tid ON mqtt_debug_audit(tid);
CREATE INDEX IF NOT EXISTS idx_debug_audit_reported ON mqtt_debug_audit(reported_at DESC);

CREATE TABLE IF NOT EXISTS mqtt_debug_session (
  id bigserial PRIMARY KEY,
  gateway_sn varchar(64),
  status varchar(32),
  opened_at timestamptz,
  expires_at timestamptz,
  closed_at timestamptz,
  last_tid varchar(64),
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_debug_session_gateway ON mqtt_debug_session(gateway_sn);
CREATE INDEX IF NOT EXISTS idx_debug_session_status ON mqtt_debug_session(status);
CREATE INDEX IF NOT EXISTS idx_debug_session_expires ON mqtt_debug_session(expires_at);

CREATE TABLE IF NOT EXISTS mqtt_firmware_task (
  id bigserial PRIMARY KEY,
  gateway_sn varchar(64),
  tid varchar(64),
  bid varchar(64),
  status varchar(32),
  result int,
  progress_percent int,
  step_key varchar(64),
  payload text,
  output text,
  rollback_payload text,
  rollback_tid varchar(64),
  rollback_status varchar(32),
  rollback_at timestamptz,
  reported_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_firmware_task_gateway ON mqtt_firmware_task(gateway_sn);
CREATE INDEX IF NOT EXISTS idx_firmware_task_tid ON mqtt_firmware_task(tid);
CREATE INDEX IF NOT EXISTS idx_firmware_task_reported ON mqtt_firmware_task(reported_at DESC);

CREATE TABLE IF NOT EXISTS mqtt_file_upload_log (
  id bigserial PRIMARY KEY,
  gateway_sn varchar(64),
  device_sn varchar(64),
  module int,
  boot_index int,
  start_time timestamptz,
  end_time timestamptz,
  size int,
  result int,
  tid varchar(64),
  reported_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_file_upload_log_gateway ON mqtt_file_upload_log(gateway_sn);
CREATE INDEX IF NOT EXISTS idx_file_upload_log_device ON mqtt_file_upload_log(device_sn);
CREATE INDEX IF NOT EXISTS idx_file_upload_log_module ON mqtt_file_upload_log(module);
CREATE INDEX IF NOT EXISTS idx_file_upload_log_reported ON mqtt_file_upload_log(reported_at DESC);

CREATE TABLE IF NOT EXISTS mqtt_file_upload_progress (
  id bigserial PRIMARY KEY,
  gateway_sn varchar(64),
  device_sn varchar(64),
  module int,
  object_key text,
  fingerprint varchar(128),
  size int,
  progress int,
  status varchar(32),
  result int,
  upload_rate int,
  finish_time timestamptz,
  current_step int,
  total_step int,
  tid varchar(64),
  reported_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_file_upload_progress_gateway ON mqtt_file_upload_progress(gateway_sn);
CREATE INDEX IF NOT EXISTS idx_file_upload_progress_device ON mqtt_file_upload_progress(device_sn);
CREATE INDEX IF NOT EXISTS idx_file_upload_progress_module ON mqtt_file_upload_progress(module);
CREATE INDEX IF NOT EXISTS idx_file_upload_progress_reported ON mqtt_file_upload_progress(reported_at DESC);

CREATE TABLE IF NOT EXISTS mqtt_custom_data (
  id bigserial PRIMARY KEY,
  gateway_sn varchar(64),
  source varchar(16),
  direction varchar(16),
  value text,
  tid varchar(64),
  bid varchar(64),
  reported_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_custom_data_gateway ON mqtt_custom_data(gateway_sn);
CREATE INDEX IF NOT EXISTS idx_custom_data_source ON mqtt_custom_data(source);
CREATE INDEX IF NOT EXISTS idx_custom_data_direction ON mqtt_custom_data(direction);
CREATE INDEX IF NOT EXISTS idx_custom_data_reported ON mqtt_custom_data(reported_at DESC);

CREATE TABLE IF NOT EXISTS mqtt_log_file (
  id bigserial PRIMARY KEY,
  gateway_sn varchar(64),
  device_sn varchar(64),
  module int,
  object_key text,
  fingerprint varchar(128),
  size int,
  progress int,
  status varchar(32),
  completed_at timestamptz,
  expires_at timestamptz,
  tid varchar(64),
  reported_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_log_file_gateway ON mqtt_log_file(gateway_sn);
CREATE INDEX IF NOT EXISTS idx_log_file_device ON mqtt_log_file(device_sn);
CREATE INDEX IF NOT EXISTS idx_log_file_module ON mqtt_log_file(module);
CREATE INDEX IF NOT EXISTS idx_log_file_object ON mqtt_log_file(object_key);
CREATE INDEX IF NOT EXISTS idx_log_file_reported ON mqtt_log_file(reported_at DESC);
CREATE INDEX IF NOT EXISTS idx_log_file_expires ON mqtt_log_file(expires_at);

CREATE TABLE IF NOT EXISTS mqtt_log_download_audit (
  id bigserial PRIMARY KEY,
  gateway_sn varchar(64),
  device_sn varchar(64),
  object_key text,
  operator varchar(64),
  remote_ip varchar(64),
  status varchar(32),
  reason text,
  requested_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_log_download_gateway ON mqtt_log_download_audit(gateway_sn);
CREATE INDEX IF NOT EXISTS idx_log_download_device ON mqtt_log_download_audit(device_sn);
CREATE INDEX IF NOT EXISTS idx_log_download_requested ON mqtt_log_download_audit(requested_at DESC);
