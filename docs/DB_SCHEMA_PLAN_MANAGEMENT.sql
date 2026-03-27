-- Plan management schema (PostgreSQL)

CREATE TABLE IF NOT EXISTS plan (
  id bigserial PRIMARY KEY,
  name varchar(128) NOT NULL,
  status varchar(16) NOT NULL,
  device_id bigint,
  route_id bigint,
  scheduled_at timestamptz,
  schedule_rule jsonb,
  description text,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_plan_status ON plan(status);
CREATE INDEX IF NOT EXISTS idx_plan_device ON plan(device_id);
CREATE INDEX IF NOT EXISTS idx_plan_schedule ON plan(scheduled_at DESC);

CREATE TABLE IF NOT EXISTS plan_approval (
  id bigserial PRIMARY KEY,
  plan_id bigint NOT NULL,
  action varchar(32) NOT NULL,
  from_status varchar(16),
  to_status varchar(16),
  reviewer varchar(64),
  reason text,
  reviewed_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_plan_approval_plan_time ON plan_approval(plan_id, reviewed_at DESC);

CREATE TABLE IF NOT EXISTS plan_schedule (
  id bigserial PRIMARY KEY,
  plan_id bigint NOT NULL,
  run_at timestamptz NOT NULL,
  window_start timestamptz,
  window_end timestamptz,
  status varchar(32) NOT NULL,
  task_id bigint,
  note text,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_plan_schedule_plan_time ON plan_schedule(plan_id, run_at DESC);
CREATE UNIQUE INDEX IF NOT EXISTS ux_plan_schedule_plan_run ON plan_schedule(plan_id, run_at);
