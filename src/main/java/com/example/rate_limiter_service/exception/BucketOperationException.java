package com.example.rate_limiter_service.exception;

/**
 * Thrown when a database operation on the rate limit bucket fails.
 * Can indicate database unavailability, lock timeouts, or data consistency issues.
 */
public class BucketOperationException extends RateLimiterException {
    public BucketOperationException(String message, Throwable cause) {
        super(message, "BUCKET_OPERATION_FAILED", cause);
    }

    public BucketOperationException(String message) {
        super(message, "BUCKET_OPERATION_FAILED");
    }
}
