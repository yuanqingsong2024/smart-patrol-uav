-- TimescaleDB policies for time-series tables
-- Requires TimescaleDB extension enabled.

-- Enable extension
CREATE EXTENSION IF NOT EXISTS timescaledb;

-- Convert tables to hypertables
-- Use smaller chunks for high-frequency telemetry/track data
SELECT create_hypertable('task_tracks', 'ts', if_not_exists => TRUE, chunk_time_interval => INTERVAL '1 day');
SELECT create_hypertable('task_telemetry', 'ts', if_not_exists => TRUE, chunk_time_interval => INTERVAL '1 day');
SELECT create_hypertable('task_events', 'created_at', if_not_exists => TRUE, chunk_time_interval => INTERVAL '7 days');
SELECT create_hypertable('op_logs', 'created_at', if_not_exists => TRUE, chunk_time_interval => INTERVAL '7 days');
SELECT create_hypertable('login_logs', 'created_at', if_not_exists => TRUE, chunk_time_interval => INTERVAL '7 days');

-- Retention policies
SELECT add_retention_policy('task_tracks', INTERVAL '365 days', if_not_exists => TRUE);
SELECT add_retention_policy('task_telemetry', INTERVAL '365 days', if_not_exists => TRUE);
SELECT add_retention_policy('task_events', INTERVAL '180 days', if_not_exists => TRUE);
SELECT add_retention_policy('op_logs', INTERVAL '365 days', if_not_exists => TRUE);
SELECT add_retention_policy('login_logs', INTERVAL '365 days', if_not_exists => TRUE);

-- Compression policies (optional)
ALTER TABLE task_tracks SET (timescaledb.compress);
ALTER TABLE task_telemetry SET (timescaledb.compress);
ALTER TABLE task_events SET (timescaledb.compress);
ALTER TABLE op_logs SET (timescaledb.compress);
ALTER TABLE login_logs SET (timescaledb.compress);

SELECT add_compression_policy('task_tracks', INTERVAL '30 days', if_not_exists => TRUE);
SELECT add_compression_policy('task_telemetry', INTERVAL '30 days', if_not_exists => TRUE);
SELECT add_compression_policy('task_events', INTERVAL '30 days', if_not_exists => TRUE);
SELECT add_compression_policy('op_logs', INTERVAL '30 days', if_not_exists => TRUE);
SELECT add_compression_policy('login_logs', INTERVAL '30 days', if_not_exists => TRUE);
