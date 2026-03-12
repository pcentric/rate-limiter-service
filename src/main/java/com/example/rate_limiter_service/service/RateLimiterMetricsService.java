package com.example.rate_limiter_service.service;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

/**
 * Service for recording rate limiter metrics.
 * Integrates with Micrometer for Prometheus export.
 */
@Service
public class RateLimiterMetricsService {
    private final MeterRegistry meterRegistry;
    private final Counter checksTotal;
    private final Counter allowedTotal;
    private final Counter deniedTotal;
    private final Timer decisionTime;

    public RateLimiterMetricsService(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;

        // Initialize metrics
        this.checksTotal = Counter.builder("rate_limit.checks.total")
                .description("Total number of rate limit checks")
                .register(meterRegistry);

        this.allowedTotal = Counter.builder("rate_limit.allowed.total")
                .description("Total number of allowed requests")
                .register(meterRegistry);

        this.deniedTotal = Counter.builder("rate_limit.denied.total")
                .description("Total number of denied requests")
                .register(meterRegistry);

        this.decisionTime = Timer.builder("rate_limit.decision.time")
                .description("Time taken to make rate limit decision")
                .publishPercentiles(0.5, 0.95, 0.99)
                .register(meterRegistry);
    }

    public void recordCheck(boolean allowed, long durationMs) {
        checksTotal.increment();
        if (allowed) {
            allowedTotal.increment();
        } else {
            deniedTotal.increment();
        }
        decisionTime.record(durationMs, TimeUnit.MILLISECONDS);
    }

    public void recordPolicyResolution(String resolutionType) {
        Counter.builder("rate_limit.policy_resolution")
                .tag("type", resolutionType)
                .description("Policy resolution method used")
                .register(meterRegistry)
                .increment();
    }

    public void recordFailSafeEvent(String mode) {
        Counter.builder("rate_limit.fail_safe_event")
                .tag("mode", mode)
                .description("Fail-safe mode event")
                .register(meterRegistry)
                .increment();
    }
}
