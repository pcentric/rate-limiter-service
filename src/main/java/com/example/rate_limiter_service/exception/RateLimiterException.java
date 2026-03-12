package com.example.rate_limiter_service.exception;

/**
 * Base exception for all rate limiter service errors.
 * Provides error code tracking for logging and client response mapping.
 */
public abstract class RateLimiterException extends RuntimeException {
    private final String errorCode;

    public RateLimiterException(String message, String errorCode) {
        super(message);
        this.errorCode = errorCode;
    }

    public RateLimiterException(String message, String errorCode, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
    }

    public String getErrorCode() {
        return errorCode;
    }
}
