package com.example.rate_limiter_service.exception;

/**
 * Thrown when rate limiting decision cannot be made and fail-closed mode is enabled.
 * This exception should result in a 503 Service Unavailable response to the client.
 */
public class RateLimitingFailureException extends RateLimiterException {
    private final boolean failOpen;

    public RateLimitingFailureException(String message, Throwable cause, boolean failOpen) {
        super(message, "RATE_LIMITING_FAILURE", cause);
        this.failOpen = failOpen;
    }

    public boolean isFailOpen() {
        return failOpen;
    }
}
