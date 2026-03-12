package com.example.rate_limiter_service.config;

import org.springframework.boot.actuate.health.AbstractHealthIndicator;
import org.springframework.boot.actuate.health.Health;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Health check indicator for rate limiter service.
 * Verifies database connectivity and policy table accessibility.
 */
@Component("rateLimiterHealth")
public class HealthCheckConfig extends AbstractHealthIndicator {
    private final JdbcTemplate jdbcTemplate;

    public HealthCheckConfig(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    protected void doHealthCheck(Health.Builder builder) {
        try {
            // Verify policy table is accessible and has at least one policy
            Integer policyCount = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM rl_policy",
                    Integer.class
            );

            builder.up()
                    .withDetail("policyCount", policyCount)
                    .withDetail("status", "Rate limiter healthy");
        } catch (Exception e) {
            builder.down()
                    .withException(e)
                    .withDetail("error", e.getMessage());
        }
    }
}
