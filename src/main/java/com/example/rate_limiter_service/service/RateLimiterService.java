package com.example.rate_limiter_service.service;

import com.example.rate_limiter_service.config.RateLimiterProperties;
import com.example.rate_limiter_service.dto.RateLimitCheckRequest;
import com.example.rate_limiter_service.dto.RateLimitCheckResponse;
import com.example.rate_limiter_service.exception.BucketOperationException;
import com.example.rate_limiter_service.exception.PolicyNotFoundException;
import com.example.rate_limiter_service.exception.RateLimitingFailureException;
import com.example.rate_limiter_service.model.Bucket;
import com.example.rate_limiter_service.model.Policy;
import com.example.rate_limiter_service.repository.BucketRepository;
import com.example.rate_limiter_service.repository.PolicyRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Core rate limiter service implementing token bucket algorithm.
 * Handles policy resolution, token calculation, and bucket state management.
 *
 * Policy resolution priority:
 * 1. tenant + apiKey + routeKey (most specific)
 * 2. tenant + apiKey
 * 3. tenant + routeKey
 * 4. tenant (default, least specific)
 */
@Service
public class RateLimiterService {
    private static final Logger logger = LoggerFactory.getLogger(RateLimiterService.class);

    private final PolicyRepository policyRepository;
    private final BucketRepository bucketRepository;
    private final DecisionLogService decisionLogService;
    private final RateLimiterMetricsService metricsService;
    private final RateLimiterProperties properties;

    public RateLimiterService(
            PolicyRepository policyRepository,
            BucketRepository bucketRepository,
            DecisionLogService decisionLogService,
            RateLimiterMetricsService metricsService,
            RateLimiterProperties properties) {
        this.policyRepository = policyRepository;
        this.bucketRepository = bucketRepository;
        this.decisionLogService = decisionLogService;
        this.metricsService = metricsService;
        this.properties = properties;
    }

    /**
     * Check if a request is allowed under the applicable rate limit policy.
     * Uses token bucket algorithm with database-level locking for concurrency safety.
     *
     * @param request The rate limit check request containing tenant, API key, and route information
     * @return Rate limit decision with remaining tokens and retry-after timing
     * @throws PolicyNotFoundException if no applicable policy exists for the request
     * @throws RateLimitingFailureException if rate limiting decision cannot be made and fail-closed mode is enabled
     */
    @Transactional
    public RateLimitCheckResponse check(RateLimitCheckRequest request) {
        long startTimeMs = System.currentTimeMillis();
        String requestId = UUID.randomUUID().toString();

        try {
            MDC.put("requestId", requestId);
            MDC.put("tenantId", request.tenantId());

            logger.debug("Rate limit check requested: tenant={}, apiKey={}, route={}, cost={}",
                    request.tenantId(), request.apiKey(), request.routeKey(), request.cost());

            // Step 1: Resolve applicable policy
            Policy policy = resolvePolicy(request);
            logger.debug("Policy resolved: id={}, ratePerSec={}, burstCapacity={}",
                    policy.id(), policy.ratePerSec(), policy.burstCapacity());

            // Step 2: Build bucket key and acquire lock
            String bucketKey = buildBucketKey(request);
            OffsetDateTime now = OffsetDateTime.now();

            // Step 3: Get or create bucket state
            Bucket bucket = getOrCreateBucket(bucketKey, policy, now);

            // Step 4: Calculate refilled tokens
            long elapsedSeconds = Duration.between(bucket.lastRefillAt(), now).getSeconds();
            BigDecimal refillAmount = policy.ratePerSec()
                    .multiply(BigDecimal.valueOf(elapsedSeconds));
            BigDecimal refilledTokens = bucket.tokens().add(refillAmount);
            BigDecimal cappedTokens = refilledTokens.min(policy.burstCapacity());

            // Step 5: Make decision and calculate remaining
            boolean allowed = cappedTokens.compareTo(request.cost()) >= 0;
            BigDecimal remaining = allowed
                    ? cappedTokens.subtract(request.cost())
                    : cappedTokens;

            long retryAfterMs = calculateRetryAfter(allowed, request.cost(), cappedTokens, policy.ratePerSec());

            // Step 6: Update bucket state
            bucketRepository.update(bucketKey, remaining, now);

            RateLimitCheckResponse response = new RateLimitCheckResponse(
                    allowed,
                    policy.burstCapacity(),
                    remaining,
                    retryAfterMs
            );

            // Step 7: Record metrics and decision log
            long durationMs = System.currentTimeMillis() - startTimeMs;
            metricsService.recordCheck(allowed, durationMs);

            if (properties.isDecisionLoggingEnabled()) {
                decisionLogService.logDecision(
                        request.tenantId(),
                        bucketKey,
                        allowed,
                        remaining,
                        retryAfterMs,
                        request.routeKey(),
                        policy.id(),
                        requestId
                );
            }

            logger.info("Rate limit decision: allowed={}, remaining={}, retryAfter={}ms, duration={}ms",
                    allowed, remaining, retryAfterMs, durationMs);

            return response;

        } catch (PolicyNotFoundException e) {
            logger.error("No policy found for request: tenant={}, apiKey={}, route={}",
                    request.tenantId(), request.apiKey(), request.routeKey());
            throw e;

        } catch (Exception e) {
            return handleFailSafeMode(e, requestId);

        } finally {
            MDC.remove("requestId");
            MDC.remove("tenantId");
        }
    }

    /**
     * Resolve the applicable policy for the request using priority-based matching.
     * Priority order (most specific to least specific):
     * 1. tenant + apiKey + routeKey
     * 2. tenant + apiKey + null
     * 3. tenant + null + routeKey
     * 4. tenant + null + null (default)
     */
    private Policy resolvePolicy(RateLimitCheckRequest request) {
        return policyRepository.resolvePolicy(
                request.tenantId(),
                request.apiKey(),
                request.routeKey()
        ).orElseThrow(() -> new PolicyNotFoundException(
                request.tenantId(),
                request.apiKey(),
                request.routeKey()
        ));
    }

    /**
     * Get existing bucket with FOR UPDATE lock or create new bucket with burst capacity.
     */
    private Bucket getOrCreateBucket(String bucketKey, Policy policy, OffsetDateTime now) {
        try {
            return bucketRepository.findByBucketKeyForUpdate(bucketKey)
                    .orElseGet(() -> {
                        try {
                            bucketRepository.insert(bucketKey, policy.burstCapacity(), now);
                            return new Bucket(bucketKey, policy.burstCapacity(), now);
                        } catch (Exception e) {
                            throw new BucketOperationException(
                                    "Failed to create bucket: " + bucketKey, e);
                        }
                    });
        } catch (Exception e) {
            throw new BucketOperationException(
                    "Failed to acquire bucket lock: " + bucketKey, e);
        }
    }

    /**
     * Calculate retry-after delay in milliseconds.
     * Returns the time needed to accumulate enough tokens for the request.
     */
    private long calculateRetryAfter(boolean allowed, BigDecimal cost, BigDecimal cappedTokens,
                                     BigDecimal ratePerSec) {
        if (allowed) {
            return 0L;
        }

        if (ratePerSec.compareTo(BigDecimal.ZERO) <= 0) {
            return Long.MAX_VALUE;
        }

        BigDecimal deficit = cost.subtract(cappedTokens);
        BigDecimal secondsNeeded = deficit.divide(ratePerSec, 6, RoundingMode.CEILING);
        return secondsNeeded.multiply(BigDecimal.valueOf(1000)).longValue();
    }

    /**
     * Handle database errors with fail-safe strategy.
     * FAIL_OPEN: Allow requests through (optimistic)
     * FAIL_CLOSED: Deny requests (conservative)
     */
    private RateLimitCheckResponse handleFailSafeMode(Exception e, String requestId) {
        boolean isFailOpen = properties.getFailSafeMode() == RateLimiterProperties.FailSafeMode.FAIL_OPEN;

        logger.error("Rate limiter error with fail-{} mode [requestId={}]",
                isFailOpen ? "OPEN" : "CLOSED", requestId, e);

        metricsService.recordFailSafeEvent(isFailOpen ? "FAIL_OPEN" : "FAIL_CLOSED");

        if (isFailOpen) {
            // Return success to avoid impact on service availability
            return new RateLimitCheckResponse(true, BigDecimal.ZERO, BigDecimal.ZERO, 0L);
        } else {
            // Throw error to enforce rate limiting
            throw new RateLimitingFailureException(
                    "Rate limiting unavailable: " + e.getMessage(),
                    e,
                    false
            );
        }
    }

    /**
     * Build bucket key from request parameters.
     * Format: "tenant:<tenantId>:key:<apiKey>:route:<routeKey>"
     */
    private String buildBucketKey(RateLimitCheckRequest request) {
        return "tenant:%s:key:%s:route:%s".formatted(
                request.tenantId(),
                request.apiKey(),
                request.routeKey()
        );
    }
}