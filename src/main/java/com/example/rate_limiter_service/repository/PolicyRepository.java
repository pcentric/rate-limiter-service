package com.example.rate_limiter_service.repository;

import com.example.rate_limiter_service.model.Policy;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository 
public class PolicyRepository {

    private final JdbcTemplate jdbcTemplate;

    public PolicyRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Optional<Policy> resolvePolicy(String tenantId, String apiKey, String routeKey) {
        String sql = """
                SELECT id, tenant_id, api_key, route_key, algorithm, rate_per_sec, burst_capacity, enabled, priority
                FROM rl_policy
                WHERE tenant_id = ?
                  AND enabled = true
                  AND (api_key = ? OR api_key IS NULL)
                  AND (route_key = ? OR route_key IS NULL)
                ORDER BY
                  (api_key IS NOT NULL) DESC,
                  (route_key IS NOT NULL) DESC,
                  priority DESC
                LIMIT 1
                """;

        List<Policy> policies = jdbcTemplate.query(
                sql,
                (rs, rowNum) -> new Policy(
                        rs.getLong("id"),
                        rs.getString("tenant_id"),
                        rs.getString("api_key"),
                        rs.getString("route_key"),
                        rs.getString("algorithm"),
                        rs.getBigDecimal("rate_per_sec"),
                        rs.getBigDecimal("burst_capacity"),
                        rs.getBoolean("enabled"),
                        rs.getInt("priority")
                ),
                tenantId, apiKey, routeKey
        );

        return policies.stream().findFirst();
    }
}