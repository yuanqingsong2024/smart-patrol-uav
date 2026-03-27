-- Additional tables for task monitoring features (PostgreSQL)

CREATE TABLE IF NOT EXISTS task_command_audit (
  id bigserial PRIMARY KEY,
  task_id bigint NOT NULL,
  command varchar(64) NOT NULL,
  note text,
  status varchar(32) NOT NULL,
  commanded_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_task_command_audit_task ON task_command_audit(task_id, commanded_at DESC);

CREATE TABLE IF NOT EXISTS task_stream_heartbeat (
  id bigserial PRIMARY KEY,
  task_id bigint NOT NULL,
  stream_type varchar(32) NOT NULL,
  latency_ms int,
  stutter boolean DEFAULT false,
  recorded_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_stream_heartbeat_task_type_time ON task_stream_heartbeat(task_id, stream_type, recorded_at DESC);

CREATE TABLE IF NOT EXISTS task_ai_event (
  id bigserial PRIMARY KEY,
  task_id bigint NOT NULL,
  label varchar(128) NOT NULL,
  confidence double precision,
  detected_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_task_ai_event_task_label_time ON task_ai_event(task_id, label, detected_at DESC);

CREATE TABLE IF NOT EXISTS task_dispatch_audit (
  id bigserial PRIMARY KEY,
  task_id bigint NOT NULL,
  plan_id bigint,
  device_id bigint,
  request_id varchar(64),
  action varchar(32),
  gateway_sn varchar(64),
  mqtt_command_id bigint,
  tid varchar(64),
  bid varchar(64),
  status varchar(32) NOT NULL,
  retry_count int DEFAULT 0,
  payload text,
  response text,
  message text,
  dispatched_at timestamptz,
  acknowledged_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_task_dispatch_task_time ON task_dispatch_audit(task_id, dispatched_at DESC);
CREATE INDEX IF NOT EXISTS idx_task_dispatch_request ON task_dispatch_audit(request_id);

CREATE TABLE IF NOT EXISTS task_status_audit (
  id bigserial PRIMARY KEY,
  task_id bigint NOT NULL,
  action varchar(32) NOT NULL,
  before_status varchar(32),
  after_status varchar(32),
  operator varchar(64),
  source varchar(32),
  reason text,
  message text,
  reported_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_task_status_audit_task_time ON task_status_audit(task_id, created_at DESC);
