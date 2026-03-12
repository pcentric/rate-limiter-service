-- Clear existing data
TRUNCATE TABLE rl_policy RESTART IDENTITY;
TRUNCATE TABLE rl_bucket;
TRUNCATE TABLE rl_decision_log;

-- Insert Tenant 1 Policies
INSERT INTO rl_policy (
  tenant_id,
  api_key,
  route_key,
  algorithm,
  rate_per_sec,
  burst_capacity,
  enabled,
  priority
) VALUES
-- Tenant1: Default policy (fallback)
('tenant1', NULL, NULL, 'TOKEN_BUCKET', 10.0, 100.0, TRUE, 0),

-- Tenant1: Premium API key baseline
('tenant1', 'api-key-premium-1', NULL, 'TOKEN_BUCKET', 100.0, 1000.0, TRUE, 10),

-- Tenant1: Standard API key baseline
('tenant1', 'api-key-standard-1', NULL, 'TOKEN_BUCKET', 10.0, 100.0, TRUE, 10),

-- Tenant1: Budget API key baseline
('tenant1', 'api-key-budget-1', NULL, 'TOKEN_BUCKET', 1.0, 10.0, TRUE, 10),

-- Tenant1: Order endpoints (conservative)
('tenant1', NULL, 'GET:/v1/orders', 'TOKEN_BUCKET', 5.0, 50.0, TRUE, 5),
('tenant1', NULL, 'POST:/v1/orders', 'TOKEN_BUCKET', 2.0, 20.0, TRUE, 5),

-- Tenant1: Payments endpoints (very conservative)
('tenant1', NULL, 'POST:/v1/payments', 'TOKEN_BUCKET', 1.0, 10.0, TRUE, 5),
('tenant1', NULL, 'GET:/v1/payments', 'TOKEN_BUCKET', 5.0, 50.0, TRUE, 5),

-- Tenant1: Premium user exemption for payments
('tenant1', 'api-key-premium-1', 'POST:/v1/payments', 'TOKEN_BUCKET', 10.0, 100.0, TRUE, 20),

-- Tenant1: Analytics endpoints (higher rate)
('tenant1', NULL, 'GET:/v1/analytics', 'TOKEN_BUCKET', 30.0, 300.0, TRUE, 5),

-- Insert Tenant 2 Policies
-- Tenant2: Default policy
('tenant2', NULL, NULL, 'TOKEN_BUCKET', 5.0, 50.0, TRUE, 0),

-- Tenant2: Enterprise API key
('tenant2', 'api-key-enterprise-2', NULL, 'TOKEN_BUCKET', 50.0, 500.0, TRUE, 10),

-- Tenant2: Standard API key
('tenant2', 'api-key-standard-2', NULL, 'TOKEN_BUCKET', 5.0, 50.0, TRUE, 10),

-- Tenant2: Resource endpoints
('tenant2', NULL, 'GET:/v2/resources', 'TOKEN_BUCKET', 10.0, 100.0, TRUE, 5),
('tenant2', NULL, 'POST:/v2/resources', 'TOKEN_BUCKET', 2.0, 20.0, TRUE, 5),

-- Insert Tenant 3 Policies (for testing multiple tenants)
-- Tenant3: Default policy
('tenant3', NULL, NULL, 'TOKEN_BUCKET', 20.0, 200.0, TRUE, 0),

-- Tenant3: Development API key
('tenant3', 'api-key-dev-3', NULL, 'TOKEN_BUCKET', 1000.0, 10000.0, TRUE, 10),

-- Insert disabled policy (testing disabled filtering)
('tenant1', 'api-key-disabled', NULL, 'TOKEN_BUCKET', 0.1, 1.0, FALSE, 10);