-- Core schema for Smart Patrol UAV (PostgreSQL)
-- Note: IDs are stored as varchar(32) to align with existing API examples.

-- 1) System / Auth
CREATE TABLE IF NOT EXISTS orgs (
  org_id varchar(32) PRIMARY KEY,
  name varchar(128) NOT NULL,
  parent_id varchar(32),
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS projects (
  project_id varchar(32) PRIMARY KEY,
  org_id varchar(32) REFERENCES orgs(org_id),
  name varchar(128) NOT NULL,
  status varchar(16) DEFAULT 'active',
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS users (
  user_id varchar(32) PRIMARY KEY,
  org_id varchar(32) REFERENCES orgs(org_id),
  name varchar(64) NOT NULL,
  email varchar(128) UNIQUE,
  phone varchar(20),
  status varchar(16) DEFAULT 'enabled',
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_users_status ON users(status);

CREATE TABLE IF NOT EXISTS roles (
  role_id varchar(32) PRIMARY KEY,
  name varchar(64) UNIQUE NOT NULL,
  created_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS permissions (
  perm_id varchar(32) PRIMARY KEY,
  code varchar(64) UNIQUE NOT NULL,
  description varchar(256)
);

CREATE TABLE IF NOT EXISTS user_roles (
  user_id varchar(32) REFERENCES users(user_id),
  role_id varchar(32) REFERENCES roles(role_id),
  PRIMARY KEY (user_id, role_id)
);
CREATE INDEX IF NOT EXISTS idx_user_roles_user ON user_roles(user_id);

CREATE TABLE IF NOT EXISTS role_permissions (
  role_id varchar(32) REFERENCES roles(role_id),
  perm_id varchar(32) REFERENCES permissions(perm_id),
  PRIMARY KEY (role_id, perm_id)
);
CREATE INDEX IF NOT EXISTS idx_role_permissions_role ON role_permissions(role_id);

-- 2) Device / Personnel
CREATE TABLE IF NOT EXISTS airports (
  airport_id varchar(32) PRIMARY KEY,
  name varchar(64) NOT NULL,
  location varchar(128),
  status varchar(16) DEFAULT 'active',
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS vendors (
  vendor_id varchar(32) PRIMARY KEY,
  name varchar(64) NOT NULL,
  contact varchar(64)
);

CREATE TABLE IF NOT EXISTS devices (
  device_id varchar(32) PRIMARY KEY,
  sn varchar(64) UNIQUE,
  model varchar(64),
  vendor_id varchar(32) REFERENCES vendors(vendor_id),
  status varchar(16),
  battery int,
  signal int,
  airport_id varchar(32) REFERENCES airports(airport_id),
  last_seen_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_devices_status ON devices(status);
CREATE INDEX IF NOT EXISTS idx_devices_airport ON devices(airport_id);

CREATE TABLE IF NOT EXISTS device_bindings (
  binding_id varchar(32) PRIMARY KEY,
  device_id varchar(32) REFERENCES devices(device_id),
  target_id varchar(32),
  type varchar(16), -- airport/payload/pilot
  created_at timestamptz DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_device_bindings_device ON device_bindings(device_id);

CREATE TABLE IF NOT EXISTS pilots (
  pilot_id varchar(32) PRIMARY KEY,
  name varchar(64) NOT NULL,
  status varchar(16),
  license_no varchar(64) UNIQUE,
  license_type varchar(32),
  valid_to date
);

CREATE TABLE IF NOT EXISTS pilot_assignments (
  assignment_id varchar(32) PRIMARY KEY,
  pilot_id varchar(32) REFERENCES pilots(pilot_id),
  task_id varchar(32),
  device_id varchar(32) REFERENCES devices(device_id),
  start_at timestamptz,
  end_at timestamptz,
  status varchar(16) DEFAULT 'assigned'
);
CREATE INDEX IF NOT EXISTS idx_pilot_assignments_pilot_time ON pilot_assignments(pilot_id, start_at, end_at);

-- 3) Routes / Plans / Tasks
CREATE TABLE IF NOT EXISTS routes (
  route_id varchar(32) PRIMARY KEY,
  project_id varchar(32) REFERENCES projects(project_id),
  name varchar(128),
  type varchar(32),
  created_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS route_waypoints (
  waypoint_id varchar(32) PRIMARY KEY,
  route_id varchar(32) REFERENCES routes(route_id),
  idx int,
  lat decimal(10,6),
  lng decimal(10,6),
  altitude int,
  speed int
);
CREATE INDEX IF NOT EXISTS idx_route_waypoints_route ON route_waypoints(route_id);

CREATE TABLE IF NOT EXISTS route_simulations (
  simulation_id varchar(32) PRIMARY KEY,
  route_id varchar(32) REFERENCES routes(route_id),
  total_distance int,
  total_time int,
  battery_usage int,
  risk_score int,
  risk_level varchar(16),
  created_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS plans (
  plan_id varchar(32) PRIMARY KEY,
  name varchar(128),
  status varchar(16),
  project_id varchar(32) REFERENCES projects(project_id),
  region_id varchar(32),
  route_id varchar(32) REFERENCES routes(route_id),
  schedule_rule jsonb,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_plans_status ON plans(status);
CREATE INDEX IF NOT EXISTS idx_plans_project ON plans(project_id);

CREATE TABLE IF NOT EXISTS plan_devices (
  plan_id varchar(32) REFERENCES plans(plan_id),
  device_id varchar(32) REFERENCES devices(device_id),
  PRIMARY KEY (plan_id, device_id)
);

CREATE TABLE IF NOT EXISTS plan_pilots (
  plan_id varchar(32) REFERENCES plans(plan_id),
  pilot_id varchar(32) REFERENCES pilots(pilot_id),
  PRIMARY KEY (plan_id, pilot_id)
);

CREATE TABLE IF NOT EXISTS plan_approvals (
  approval_id varchar(32) PRIMARY KEY,
  plan_id varchar(32) REFERENCES plans(plan_id),
  result varchar(16),
  reason varchar(256),
  reviewer_id varchar(32) REFERENCES users(user_id),
  reviewed_at timestamptz
);

CREATE TABLE IF NOT EXISTS plan_schedule (
  schedule_id varchar(32) PRIMARY KEY,
  plan_id varchar(32) REFERENCES plans(plan_id),
  run_at timestamptz,
  window_start timestamptz,
  window_end timestamptz,
  status varchar(16)
);
CREATE INDEX IF NOT EXISTS idx_schedule_plan_run ON plan_schedule(plan_id, run_at);

CREATE TABLE IF NOT EXISTS tasks (
  task_id varchar(32) PRIMARY KEY,
  name varchar(128),
  status varchar(16),
  plan_id varchar(32) REFERENCES plans(plan_id),
  route_id varchar(32) REFERENCES routes(route_id),
  device_id varchar(32) REFERENCES devices(device_id),
  pilot_id varchar(32) REFERENCES pilots(pilot_id),
  start_at timestamptz,
  end_at timestamptz,
  progress int,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_tasks_status ON tasks(status);
CREATE INDEX IF NOT EXISTS idx_tasks_plan ON tasks(plan_id);

CREATE TABLE IF NOT EXISTS task_audits (
  audit_id varchar(32) PRIMARY KEY,
  task_id varchar(32) REFERENCES tasks(task_id),
  operator_id varchar(32) REFERENCES users(user_id),
  action varchar(32),
  before_status varchar(16),
  after_status varchar(16),
  reason varchar(256),
  created_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS task_events (
  event_id varchar(32) PRIMARY KEY,
  task_id varchar(32) REFERENCES tasks(task_id),
  event varchar(64),
  message text,
  created_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS task_tracks (
  track_id varchar(32) PRIMARY KEY,
  task_id varchar(32) REFERENCES tasks(task_id),
  ts bigint,
  lat decimal(10,6),
  lng decimal(10,6),
  altitude int,
  speed int,
  heading int
);
CREATE INDEX IF NOT EXISTS idx_task_tracks_task_ts ON task_tracks(task_id, ts);

CREATE TABLE IF NOT EXISTS task_telemetry (
  telemetry_id varchar(32) PRIMARY KEY,
  task_id varchar(32) REFERENCES tasks(task_id),
  ts bigint,
  battery int,
  signal int,
  payload_status varchar(32),
  temp int
);
CREATE INDEX IF NOT EXISTS idx_task_telemetry_task_ts ON task_telemetry(task_id, ts);

-- 4) Media / Resources
CREATE TABLE IF NOT EXISTS media (
  media_id varchar(32) PRIMARY KEY,
  project_id varchar(32) REFERENCES projects(project_id),
  type varchar(16),
  name varchar(256),
  size bigint,
  bucket varchar(64),
  object_key varchar(512),
  created_at timestamptz DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_media_type ON media(type);

-- 5) Customers
CREATE TABLE IF NOT EXISTS customers (
  customer_id varchar(32) PRIMARY KEY,
  name varchar(128),
  status varchar(16),
  contact varchar(64),
  phone varchar(20)
);

CREATE TABLE IF NOT EXISTS customer_requests (
  request_id varchar(32) PRIMARY KEY,
  customer_id varchar(32) REFERENCES customers(customer_id),
  priority varchar(16),
  status varchar(16),
  description text
);

-- 6) Algorithms
CREATE TABLE IF NOT EXISTS algorithms (
  algo_id varchar(32) PRIMARY KEY,
  name varchar(128),
  version varchar(64),
  status varchar(16),
  created_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS algorithm_configs (
  config_id varchar(32) PRIMARY KEY,
  algo_id varchar(32) REFERENCES algorithms(algo_id),
  params jsonb,
  traffic_percent int,
  updated_at timestamptz DEFAULT now()
);

-- 7) Messages / Profile
CREATE TABLE IF NOT EXISTS messages (
  message_id varchar(32) PRIMARY KEY,
  title varchar(128),
  content text,
  created_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS message_reads (
  message_id varchar(32) REFERENCES messages(message_id),
  user_id varchar(32) REFERENCES users(user_id),
  read_at timestamptz DEFAULT now(),
  PRIMARY KEY (message_id, user_id)
);

-- 8) Logs
CREATE TABLE IF NOT EXISTS op_logs (
  log_id varchar(32) PRIMARY KEY,
  operator_id varchar(32) REFERENCES users(user_id),
  action varchar(64),
  target_id varchar(64),
  result varchar(16),
  created_at timestamptz DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_op_logs_operator ON op_logs(operator_id);

CREATE TABLE IF NOT EXISTS login_logs (
  log_id varchar(32) PRIMARY KEY,
  user_id varchar(32) REFERENCES users(user_id),
  ip varchar(64),
  device varchar(128),
  created_at timestamptz DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_login_logs_user ON login_logs(user_id);
