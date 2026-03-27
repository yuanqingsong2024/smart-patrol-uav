-- Tables for device management module (PostgreSQL)
-- Note: This file is for reference only. Do not execute automatically.

CREATE TABLE IF NOT EXISTS fleet_device (
  id bigserial PRIMARY KEY,
  serial_number varchar(64) NOT NULL,
  name varchar(128),
  status varchar(32) NOT NULL DEFAULT 'OFFLINE',
  battery_level int,
  health_status varchar(32),
  last_seen_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);
CREATE UNIQUE INDEX IF NOT EXISTS uq_fleet_device_sn ON fleet_device(serial_number);
CREATE INDEX IF NOT EXISTS idx_fleet_device_status ON fleet_device(status);

CREATE TABLE IF NOT EXISTS fleet_vendor (
  id bigserial PRIMARY KEY,
  name varchar(128) NOT NULL,
  code varchar(64),
  status varchar(16) NOT NULL DEFAULT 'ACTIVE',
  contact varchar(64),
  phone varchar(32),
  description text,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);
CREATE UNIQUE INDEX IF NOT EXISTS uq_fleet_vendor_code ON fleet_vendor(code);
CREATE INDEX IF NOT EXISTS idx_fleet_vendor_status ON fleet_vendor(status);

CREATE TABLE IF NOT EXISTS fleet_dock (
  id bigserial PRIMARY KEY,
  name varchar(128) NOT NULL,
  code varchar(64),
  status varchar(16) NOT NULL DEFAULT 'OFFLINE',
  vendor_id bigint REFERENCES fleet_vendor(id),
  location varchar(255),
  description text,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);
CREATE UNIQUE INDEX IF NOT EXISTS uq_fleet_dock_code ON fleet_dock(code);
CREATE INDEX IF NOT EXISTS idx_fleet_dock_status ON fleet_dock(status);
CREATE INDEX IF NOT EXISTS idx_fleet_dock_vendor ON fleet_dock(vendor_id);

CREATE TABLE IF NOT EXISTS fleet_device_binding (
  id bigserial PRIMARY KEY,
  device_id bigint NOT NULL REFERENCES fleet_device(id),
  dock_id bigint NOT NULL REFERENCES fleet_dock(id),
  status varchar(16) NOT NULL DEFAULT 'BOUND',
  bound_at timestamptz,
  unbound_at timestamptz,
  note text,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_fleet_binding_device ON fleet_device_binding(device_id);
CREATE INDEX IF NOT EXISTS idx_fleet_binding_dock ON fleet_device_binding(dock_id);
CREATE INDEX IF NOT EXISTS idx_fleet_binding_status ON fleet_device_binding(status);
CREATE UNIQUE INDEX IF NOT EXISTS uq_fleet_binding_device_bound ON fleet_device_binding(device_id) WHERE status = 'BOUND';
CREATE UNIQUE INDEX IF NOT EXISTS uq_fleet_binding_dock_bound ON fleet_device_binding(dock_id) WHERE status = 'BOUND';

CREATE TABLE IF NOT EXISTS fleet_maintenance_plan (
  id bigserial PRIMARY KEY,
  target_type varchar(16) NOT NULL,
  target_id bigint NOT NULL,
  title varchar(128) NOT NULL,
  scheduled_at timestamptz,
  status varchar(16) NOT NULL DEFAULT 'PLANNED',
  description text,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_fleet_plan_target ON fleet_maintenance_plan(target_type, target_id);
CREATE INDEX IF NOT EXISTS idx_fleet_plan_status ON fleet_maintenance_plan(status);
CREATE INDEX IF NOT EXISTS idx_fleet_plan_schedule ON fleet_maintenance_plan(scheduled_at DESC);

CREATE TABLE IF NOT EXISTS fleet_maintenance_record (
  id bigserial PRIMARY KEY,
  plan_id bigint REFERENCES fleet_maintenance_plan(id),
  target_type varchar(16) NOT NULL,
  target_id bigint NOT NULL,
  performed_at timestamptz,
  engineer varchar(64),
  result varchar(16),
  notes text,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_fleet_record_plan ON fleet_maintenance_record(plan_id);
CREATE INDEX IF NOT EXISTS idx_fleet_record_target ON fleet_maintenance_record(target_type, target_id);
CREATE INDEX IF NOT EXISTS idx_fleet_record_time ON fleet_maintenance_record(performed_at DESC);

CREATE TABLE IF NOT EXISTS fleet_issue (
  id bigserial PRIMARY KEY,
  target_type varchar(16) NOT NULL,
  target_id bigint NOT NULL,
  title varchar(128) NOT NULL,
  level varchar(16) NOT NULL DEFAULT 'MEDIUM',
  status varchar(16) NOT NULL DEFAULT 'OPEN',
  description text,
  reported_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_fleet_issue_target ON fleet_issue(target_type, target_id);
CREATE INDEX IF NOT EXISTS idx_fleet_issue_status ON fleet_issue(status);
CREATE INDEX IF NOT EXISTS idx_fleet_issue_level ON fleet_issue(level);
CREATE INDEX IF NOT EXISTS idx_fleet_issue_reported ON fleet_issue(reported_at DESC);

CREATE TABLE IF NOT EXISTS fleet_device_org_binding (
  id bigserial PRIMARY KEY,
  device_sn varchar(64) NOT NULL,
  gateway_sn varchar(64),
  organization_id varchar(64),
  organization_name varchar(128),
  device_callsign varchar(128),
  is_bound boolean,
  last_reported_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_fleet_org_binding_device ON fleet_device_org_binding(device_sn);
CREATE INDEX IF NOT EXISTS idx_fleet_org_binding_org ON fleet_device_org_binding(organization_id);
CREATE INDEX IF NOT EXISTS idx_fleet_org_binding_reported ON fleet_device_org_binding(last_reported_at DESC);

CREATE TABLE IF NOT EXISTS fleet_device_binding_code (
  id bigserial PRIMARY KEY,
  device_sn varchar(64) NOT NULL,
  binding_code varchar(64) NOT NULL,
  status varchar(16) NOT NULL DEFAULT 'ACTIVE',
  expires_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_fleet_binding_code_device ON fleet_device_binding_code(device_sn);
CREATE INDEX IF NOT EXISTS idx_fleet_binding_code_status ON fleet_device_binding_code(status);

CREATE TABLE IF NOT EXISTS fleet_device_asset (
  id bigserial PRIMARY KEY,
  gateway_sn varchar(64) NOT NULL,
  device_sn varchar(64) NOT NULL,
  device_role varchar(32),
  domain varchar(32),
  product_type int,
  product_sub_type int,
  channel_index varchar(32),
  thing_version varchar(64),
  device_secret varchar(128),
  nonce varchar(128),
  last_seen_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);
CREATE UNIQUE INDEX IF NOT EXISTS uk_device_asset ON fleet_device_asset(gateway_sn, device_sn);
CREATE INDEX IF NOT EXISTS idx_device_asset_gateway ON fleet_device_asset(gateway_sn);
CREATE INDEX IF NOT EXISTS idx_device_asset_sn ON fleet_device_asset(device_sn);

CREATE TABLE IF NOT EXISTS personnel_pilot (
  id bigserial PRIMARY KEY,
  name varchar(64) NOT NULL,
  status varchar(16) NOT NULL DEFAULT 'AVAILABLE',
  license_no varchar(64),
  license_type varchar(32),
  license_status varchar(16) NOT NULL DEFAULT 'VALID',
  valid_from timestamptz,
  valid_to timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);
CREATE UNIQUE INDEX IF NOT EXISTS uq_personnel_pilot_license ON personnel_pilot(license_no);
CREATE INDEX IF NOT EXISTS idx_personnel_pilot_status ON personnel_pilot(status);
CREATE INDEX IF NOT EXISTS idx_personnel_pilot_license_status ON personnel_pilot(license_status);

CREATE TABLE IF NOT EXISTS personnel_pilot_assignment (
  id bigserial PRIMARY KEY,
  pilot_id bigint NOT NULL REFERENCES personnel_pilot(id),
  task_id bigint,
  device_id bigint REFERENCES fleet_device(id),
  start_at timestamptz,
  end_at timestamptz,
  status varchar(16) NOT NULL DEFAULT 'ASSIGNED',
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_personnel_assignment_pilot ON personnel_pilot_assignment(pilot_id);
CREATE INDEX IF NOT EXISTS idx_personnel_assignment_time ON personnel_pilot_assignment(pilot_id, start_at, end_at);
CREATE INDEX IF NOT EXISTS idx_personnel_assignment_status ON personnel_pilot_assignment(status);

CREATE TABLE IF NOT EXISTS personnel_pilot_flight_record (
  id bigserial PRIMARY KEY,
  pilot_id bigint NOT NULL REFERENCES personnel_pilot(id),
  task_id bigint,
  device_id bigint REFERENCES fleet_device(id),
  route_id bigint,
  start_at timestamptz,
  end_at timestamptz,
  flight_time_minutes int,
  flight_distance_km double precision,
  result varchar(16) NOT NULL DEFAULT 'COMPLETED',
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_personnel_flight_record_pilot ON personnel_pilot_flight_record(pilot_id);
CREATE INDEX IF NOT EXISTS idx_personnel_flight_record_time ON personnel_pilot_flight_record(start_at DESC);
