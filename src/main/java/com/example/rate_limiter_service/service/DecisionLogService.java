package com.example.rate_limiter_service.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * Service for asynchronously logging rate limit decisions to the audit log.
 * Used for compliance, monitoring, and troubleshooting.
 */
@Service
public class DecisionLogService {
    private static final Logger logger = LoggerFactory.getLogger(DecisionLogService.class);

    private final JdbcTemplate jdbcTemplate;

    public DecisionLogService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * Log a rate limit decision asynchronously.
     * Non-blocking operation that should not affect rate limit decision latency.
     */
    @Async
    public void logDecision(
            String tenantId,
            String bucketKey,
            boolean allowed,
            BigDecimal remaining,
            long retryAfterMs,
            String routeKey,
            Long policyId,
            String requestId) {

        try {
            String sql = """
                    INSERT INTO rl_decision_log (
                        tenant_id, bucket_key, allowed, remaining,
                        retry_after_ms, route_key, policy_id, request_id, ts
                    ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """;

            jdbcTemplate.update(sql,
                    tenantId,
                    bucketKey,
                    allowed,
                    remaining,
                    retryAfterMs,
                    routeKey,
                    policyId,
                    requestId,
                    OffsetDateTime.now());
        } catch (Exception e) {
            // Log but don't fail - decision logging should not impact rate limiter availability
            logger.warn("Failed to log decision for bucket {} [requestId={}]: {}",
                    bucketKey, requestId, e.getMessage());
        }
    }
}
