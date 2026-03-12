-- Rate Limiter Policy Table
CREATE TABLE rl_policy (
  id BIGSERIAL PRIMARY KEY,
  tenant_id TEXT NOT NULL,
  api_key TEXT NULL,
  route_key TEXT NULL,
  algorithm TEXT NOT NULL,
  rate_per_sec NUMERIC(18,6) NOT NULL,
  burst_capacity NUMERIC(18,6) NOT NULL,
  enabled BOOLEAN NOT NULL DEFAULT TRUE,
  priority INT NOT NULL DEFAULT 0,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- Indexes for efficient policy resolution
-- Priority: (tenant+apiKey+routeKey) > (tenant+apiKey) > (tenant+routeKey) > (tenant)
CREATE INDEX idx_rl_policy_tenant_enabled
  ON rl_policy(tenant_id, enabled)
  WHERE enabled = true;

CREATE INDEX idx_rl_policy_resolution
  ON rl_policy(tenant_id, enabled, api_key, route_key)
  WHERE enabled = true;

-- Token Bucket State Table
CREATE TABLE rl_bucket (
  bucket_key TEXT PRIMARY KEY,
  tokens NUMERIC(18,6) NOT NULL,
  last_refill_at TIMESTAMPTZ NOT NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- Rate Limit Decision Audit Log
CREATE TABLE rl_decision_log (
  id BIGSERIAL PRIMARY KEY,
  ts TIMESTAMPTZ NOT NULL DEFAULT now(),
  tenant_id TEXT NOT NULL,
  bucket_key TEXT NOT NULL,
  allowed BOOLEAN NOT NULL,
  remaining NUMERIC(18,6) NOT NULL,
  retry_after_ms BIGINT NOT NULL,
  route_key TEXT NULL,
  policy_id BIGINT NULL REFERENCES rl_policy(id),
  request_id TEXT NULL
);

-- Indexes for decision log queries and retention policies
CREATE INDEX idx_rl_decision_log_tenant_ts
  ON rl_decision_log(tenant_id, ts DESC);

CREATE INDEX idx_rl_decision_log_ts
  ON rl_decision_log(ts DESC);