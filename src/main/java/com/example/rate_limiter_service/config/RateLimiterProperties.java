package com.example.rate_limiter_service.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Configuration properties for rate limiter behavior.
 * Supports fail-open vs fail-closed mode and decision logging configuration.
 */
@Component
@ConfigurationProperties(prefix = "rate-limiter")
public class RateLimiterProperties {

    public enum FailSafeMode {
        /**
         * On database errors, allow requests through (optimistic).
         * Reduces availability impact but may allow exceeding intended limits.
         */
        FAIL_OPEN,
        /**
         * On database errors, deny requests (conservative).
         * Ensures limits are enforced but may impact availability.
         */
        FAIL_CLOSED
    }

    /**
     * Fail-safe strategy when database operations fail.
     * Default: FAIL_OPEN
     */
    private FailSafeMode failSafeMode = FailSafeMode.FAIL_OPEN;

    /**
     * Enable decision logging to rl_decision_log table.
     * Default: true
     */
    private boolean decisionLoggingEnabled = true;

    /**
     * Batch size for async decision logging.
     * Default: 100
     */
    private int decisionLogBatchSize = 100;

    /**
     * Enable Prometheus metrics export.
     * Default: true
     */
    private boolean metricsEnabled = true;

    /**
     * Database connection timeout in milliseconds.
     * Default: 10000 (10 seconds)
     */
    private long connectionTimeoutMs = 10000;

    public FailSafeMode getFailSafeMode() {
        return failSafeMode;
    }

    public void setFailSafeMode(FailSafeMode failSafeMode) {
        this.failSafeMode = failSafeMode;
    }

    public boolean isDecisionLoggingEnabled() {
        return decisionLoggingEnabled;
    }

    public void setDecisionLoggingEnabled(boolean decisionLoggingEnabled) {
        this.decisionLoggingEnabled = decisionLoggingEnabled;
    }

    public int getDecisionLogBatchSize() {
        return decisionLogBatchSize;
    }

    public void setDecisionLogBatchSize(int decisionLogBatchSize) {
        this.decisionLogBatchSize = decisionLogBatchSize;
    }

    public boolean isMetricsEnabled() {
        return metricsEnabled;
    }

    public void setMetricsEnabled(boolean metricsEnabled) {
        this.metricsEnabled = metricsEnabled;
    }

    public long getConnectionTimeoutMs() {
        return connectionTimeoutMs;
    }

    public void setConnectionTimeoutMs(long connectionTimeoutMs) {
        this.connectionTimeoutMs = connectionTimeoutMs;
    }
}
