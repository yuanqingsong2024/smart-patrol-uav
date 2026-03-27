-- Auth accounts for Smart Patrol (PostgreSQL)

CREATE TABLE IF NOT EXISTS auth_account (
  id bigserial PRIMARY KEY,
  username varchar(64) NOT NULL UNIQUE,
  password varchar(128) NOT NULL,
  display_name varchar(64),
  status varchar(16) DEFAULT 'ENABLED',
  role_code varchar(32),
  permissions text,
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE TABLE IF NOT EXISTS login_log (
  id bigserial PRIMARY KEY,
  user_id varchar(64),
  ip varchar(64),
  device varchar(255),
  result varchar(32) NOT NULL,
  reason varchar(255),
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_login_log_user_id_created_at ON login_log (user_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_login_log_ip_created_at ON login_log (ip, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_login_log_result_created_at ON login_log (result, created_at DESC);

CREATE TABLE IF NOT EXISTS op_log (
  id bigserial PRIMARY KEY,
  operator_id varchar(64),
  action varchar(128) NOT NULL,
  target_id varchar(64),
  result varchar(32) NOT NULL,
  message varchar(255),
  remote_ip varchar(64),
  user_agent varchar(255),
  created_at timestamptz DEFAULT now(),
  updated_at timestamptz DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_op_log_operator_created_at ON op_log (operator_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_op_log_action_created_at ON op_log (action, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_op_log_result_created_at ON op_log (result, created_at DESC);

INSERT INTO auth_account (username, password, display_name, status, role_code, permissions)
VALUES
  ('admin', 'pbkdf2$120000$mBS/I+KKtN4Rtl8jj1nFqA==$WZ8qYkcPMWEhrRuA9IBs/5503uwqbxX9NP5OUeuQAV4=', '管理员', 'ENABLED', 'admin', 'template:admin'),
  ('superadmin', 'pbkdf2$120000$mBS/I+KKtN4Rtl8jj1nFqA==$WZ8qYkcPMWEhrRuA9IBs/5503uwqbxX9NP5OUeuQAV4=', '超级管理员', 'ENABLED', 'admin', 'template:admin'),
  ('demo', 'pbkdf2$120000$dRvSaxIU6ubzIDD6b//5vQ==$rAUKCOaYd44l5nJOCyB8N9uCCuCfkUF+339vjj/CIhM=', '演示账号', 'ENABLED', 'viewer', 'template:viewer')
ON CONFLICT (username) DO NOTHING;
