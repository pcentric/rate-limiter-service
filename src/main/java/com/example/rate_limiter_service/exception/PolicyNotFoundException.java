package com.example.rate_limiter_service.exception;

/**
 * Thrown when no matching rate limit policy is found for the given tenant, API key, and route.
 */
public class PolicyNotFoundException extends RateLimiterException {
    public PolicyNotFoundException(String tenantId, String apiKey, String routeKey) {
        super(
            String.format("No policy found for tenant=%s, apiKey=%s, routeKey=%s", tenantId, apiKey, routeKey),
            "POLICY_NOT_FOUND"
        );
    }
}
