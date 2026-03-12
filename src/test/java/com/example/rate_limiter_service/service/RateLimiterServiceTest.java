package com.example.rate_limiter_service.service;

import com.example.rate_limiter_service.config.RateLimiterProperties;
import com.example.rate_limiter_service.dto.RateLimitCheckRequest;
import com.example.rate_limiter_service.dto.RateLimitCheckResponse;
import com.example.rate_limiter_service.exception.PolicyNotFoundException;
import com.example.rate_limiter_service.model.Bucket;
import com.example.rate_limiter_service.model.Policy;
import com.example.rate_limiter_service.repository.BucketRepository;
import com.example.rate_limiter_service.repository.PolicyRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * Unit tests for RateLimiterService.
 * Tests policy resolution, token bucket calculations, and error handling.
 */
@ExtendWith(MockitoExtension.class)
class RateLimiterServiceTest {

    private RateLimiterService rateLimiterService;

    @Mock
    private PolicyRepository policyRepository;

    @Mock
    private BucketRepository bucketRepository;

    @Mock
    private DecisionLogService decisionLogService;

    @Mock
    private RateLimiterMetricsService metricsService;

    private RateLimiterProperties properties;

    @BeforeEach
    void setUp() {
        properties = new RateLimiterProperties();
        properties.setFailSafeMode(RateLimiterProperties.FailSafeMode.FAIL_OPEN);
        properties.setDecisionLoggingEnabled(false);

        rateLimiterService = new RateLimiterService(
                policyRepository,
                bucketRepository,
                decisionLogService,
                metricsService,
                properties
        );
    }

    @Test
    void testCheckAllowedRequest() {
        // Arrange
        RateLimitCheckRequest request = new RateLimitCheckRequest(
                "tenant1",
                "api-key-1",
                "GET:/api/test",
                BigDecimal.ONE
        );

        Policy policy = new Policy(
                1L,
                "tenant1",
                "api-key-1",
                null,
                "TOKEN_BUCKET",
                BigDecimal.TEN, // 10 tokens/sec
                BigDecimal.valueOf(100), // 100 burst capacity
                true,
                1
        );

        OffsetDateTime now = OffsetDateTime.now();
        Bucket bucket = new Bucket(
                "tenant:tenant1:key:api-key-1:route:GET:/api/test",
                BigDecimal.valueOf(50), // 50 tokens available
                now
        );

        when(policyRepository.resolvePolicy("tenant1", "api-key-1", "GET:/api/test"))
                .thenReturn(Optional.of(policy));
        when(bucketRepository.findByBucketKeyForUpdate(anyString()))
                .thenReturn(Optional.of(bucket));

        // Act
        RateLimitCheckResponse response = rateLimiterService.check(request);

        // Assert
        assertTrue(response.allowed());
        assertEquals(BigDecimal.valueOf(49), response.remaining());
        assertEquals(0, response.retryAfterMs());
        verify(bucketRepository, times(1)).update(anyString(), any(BigDecimal.class), any(OffsetDateTime.class));
    }

    @Test
    void testCheckDeniedRequest() {
        // Arrange
        RateLimitCheckRequest request = new RateLimitCheckRequest(
                "tenant1",
                "api-key-1",
                "GET:/api/test",
                BigDecimal.TEN // Request cost: 10 tokens
        );

        Policy policy = new Policy(
                1L,
                "tenant1",
                "api-key-1",
                null,
                "TOKEN_BUCKET",
                BigDecimal.TEN, // 10 tokens/sec
                BigDecimal.valueOf(100),
                true,
                1
        );

        OffsetDateTime now = OffsetDateTime.now();
        Bucket bucket = new Bucket(
                "tenant:tenant1:key:api-key-1:route:GET:/api/test",
                BigDecimal.valueOf(5), // Only 5 tokens available
                now
        );

        when(policyRepository.resolvePolicy("tenant1", "api-key-1", "GET:/api/test"))
                .thenReturn(Optional.of(policy));
        when(bucketRepository.findByBucketKeyForUpdate(anyString()))
                .thenReturn(Optional.of(bucket));

        // Act
        RateLimitCheckResponse response = rateLimiterService.check(request);

        // Assert
        assertFalse(response.allowed());
        assertEquals(BigDecimal.valueOf(5), response.remaining());
        assertTrue(response.retryAfterMs() > 0); // Should have retry-after
    }

    @Test
    void testPolicyNotFound() {
        // Arrange
        RateLimitCheckRequest request = new RateLimitCheckRequest(
                "unknown-tenant",
                "api-key-1",
                "GET:/api/test",
                BigDecimal.ONE
        );

        when(policyRepository.resolvePolicy("unknown-tenant", "api-key-1", "GET:/api/test"))
                .thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(PolicyNotFoundException.class, () -> rateLimiterService.check(request));
    }

    @Test
    void testTokenRefillCalculation() {
        // Arrange: Create bucket with old refill time to test refill logic
        RateLimitCheckRequest request = new RateLimitCheckRequest(
                "tenant1",
                "api-key-1",
                "GET:/api/test",
                BigDecimal.ONE
        );

        Policy policy = new Policy(
                1L,
                "tenant1",
                "api-key-1",
                null,
                "TOKEN_BUCKET",
                BigDecimal.TEN, // 10 tokens per second
                BigDecimal.valueOf(100),
                true,
                1
        );

        OffsetDateTime oldTime = OffsetDateTime.now().minusSeconds(5);
        Bucket bucket = new Bucket(
                "tenant:tenant1:key:api-key-1:route:GET:/api/test",
                BigDecimal.valueOf(50), // Started with 50 tokens
                oldTime // 5 seconds ago
        );

        when(policyRepository.resolvePolicy("tenant1", "api-key-1", "GET:/api/test"))
                .thenReturn(Optional.of(policy));
        when(bucketRepository.findByBucketKeyForUpdate(anyString()))
                .thenReturn(Optional.of(bucket));

        // Act
        RateLimitCheckResponse response = rateLimiterService.check(request);

        // Assert
        // Expected tokens: 50 + (10 tokens/sec * 5 sec) = 100 (capped at burst capacity)
        // After consuming 1 token: 99
        assertTrue(response.allowed());
        assertEquals(BigDecimal.valueOf(99), response.remaining());
    }

    @Test
    void testNewBucketCreation() {
        // Arrange: No existing bucket
        RateLimitCheckRequest request = new RateLimitCheckRequest(
                "tenant1",
                "api-key-new",
                "GET:/api/new",
                BigDecimal.ONE
        );

        Policy policy = new Policy(
                1L,
                "tenant1",
                "api-key-new",
                null,
                "TOKEN_BUCKET",
                BigDecimal.TEN,
                BigDecimal.valueOf(50), // Burst capacity: 50
                true,
                1
        );

        when(policyRepository.resolvePolicy("tenant1", "api-key-new", "GET:/api/new"))
                .thenReturn(Optional.of(policy));
        when(bucketRepository.findByBucketKeyForUpdate(anyString()))
                .thenReturn(Optional.empty()); // No existing bucket

        // Act
        RateLimitCheckResponse response = rateLimiterService.check(request);

        // Assert
        assertTrue(response.allowed());
        assertEquals(BigDecimal.valueOf(49), response.remaining()); // 50 - 1
        verify(bucketRepository, times(1)).insert(anyString(), any(BigDecimal.class), any(OffsetDateTime.class));
    }

    @Test
    void testRetryAfterCalculation() {
        // Arrange: Request exceeds available tokens
        RateLimitCheckRequest request = new RateLimitCheckRequest(
                "tenant1",
                "api-key-1",
                "GET:/api/test",
                BigDecimal.valueOf(20) // Request 20 tokens
        );

        Policy policy = new Policy(
                1L,
                "tenant1",
                "api-key-1",
                null,
                "TOKEN_BUCKET",
                BigDecimal.TEN, // 10 tokens per second
                BigDecimal.valueOf(100),
                true,
                1
        );

        OffsetDateTime now = OffsetDateTime.now();
        Bucket bucket = new Bucket(
                "tenant:tenant1:key:api-key-1:route:GET:/api/test",
                BigDecimal.valueOf(5), // Only 5 tokens available
                now
        );

        when(policyRepository.resolvePolicy("tenant1", "api-key-1", "GET:/api/test"))
                .thenReturn(Optional.of(policy));
        when(bucketRepository.findByBucketKeyForUpdate(anyString()))
                .thenReturn(Optional.of(bucket));

        // Act
        RateLimitCheckResponse response = rateLimiterService.check(request);

        // Assert
        // Deficit: 20 - 5 = 15 tokens needed
        // Time needed: 15 / 10 = 1.5 seconds = 1500 milliseconds
        assertFalse(response.allowed());
        assertEquals(1500, response.retryAfterMs());
    }
}
