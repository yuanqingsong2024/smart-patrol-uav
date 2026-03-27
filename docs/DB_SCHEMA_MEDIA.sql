-- Additional tables for media library (PostgreSQL)

CREATE TABLE IF NOT EXISTS media_asset (
  id bigserial PRIMARY KEY,
  project_id varchar(64),
  plan_id bigint,
  task_id bigint,
  type varchar(32),
  name varchar(256),
  size bigint,
  content_type varchar(128),
  bucket varchar(64),
  object_key varchar(512),
  checksum varchar(128),
  source varchar(32),
  status varchar(32),
  deleted_at timestamptz,
  purged_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_media_asset_type ON media_asset(type);
CREATE INDEX IF NOT EXISTS idx_media_asset_status ON media_asset(status);
CREATE INDEX IF NOT EXISTS idx_media_asset_project ON media_asset(project_id);
CREATE INDEX IF NOT EXISTS idx_media_asset_object_key ON media_asset(object_key);

CREATE TABLE IF NOT EXISTS media_upload_session (
  id bigserial PRIMARY KEY,
  upload_id varchar(64) NOT NULL,
  request_id varchar(64),
  media_id bigint,
  bucket varchar(64),
  object_key varchar(512),
  status varchar(32),
  signature varchar(128),
  expires_at timestamptz,
  callback_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);
CREATE UNIQUE INDEX IF NOT EXISTS idx_media_upload_session_upload ON media_upload_session(upload_id);
CREATE INDEX IF NOT EXISTS idx_media_upload_session_request ON media_upload_session(request_id);
CREATE INDEX IF NOT EXISTS idx_media_upload_session_object_key ON media_upload_session(object_key);

CREATE TABLE IF NOT EXISTS media_stream_index (
  id bigserial PRIMARY KEY,
  stream_id varchar(64),
  media_id bigint,
  project_id varchar(64),
  task_id bigint,
  device_id bigint,
  type varchar(32),
  name varchar(256),
  url text,
  protocol varchar(32),
  source varchar(32),
  status varchar(32),
  started_at timestamptz,
  ended_at timestamptz,
  expires_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_media_stream_type ON media_stream_index(type);
CREATE INDEX IF NOT EXISTS idx_media_stream_status ON media_stream_index(status);
CREATE INDEX IF NOT EXISTS idx_media_stream_project ON media_stream_index(project_id);
CREATE INDEX IF NOT EXISTS idx_media_stream_task ON media_stream_index(task_id);
CREATE INDEX IF NOT EXISTS idx_media_stream_device ON media_stream_index(device_id);
CREATE INDEX IF NOT EXISTS idx_media_stream_stream_id ON media_stream_index(stream_id);

CREATE TABLE IF NOT EXISTS media_fingerprint (
  id bigserial PRIMARY KEY,
  fingerprint varchar(128) NOT NULL,
  media_id bigint,
  object_key varchar(512),
  size bigint,
  checksum varchar(128),
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);
CREATE UNIQUE INDEX IF NOT EXISTS idx_media_fingerprint_key ON media_fingerprint(fingerprint);

CREATE TABLE IF NOT EXISTS media_waypoint_file (
  id bigserial PRIMARY KEY,
  media_id bigint,
  project_id varchar(64),
  task_id bigint,
  name varchar(256),
  object_key varchar(512),
  bucket varchar(64),
  size bigint,
  checksum varchar(128),
  status varchar(32),
  favorite boolean DEFAULT false,
  source varchar(32),
  uploaded_at timestamptz,
  expires_at timestamptz,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_media_waypoint_project ON media_waypoint_file(project_id);
CREATE INDEX IF NOT EXISTS idx_media_waypoint_task ON media_waypoint_file(task_id);
CREATE INDEX IF NOT EXISTS idx_media_waypoint_name ON media_waypoint_file(name);
CREATE INDEX IF NOT EXISTS idx_media_waypoint_favorite ON media_waypoint_file(favorite);
