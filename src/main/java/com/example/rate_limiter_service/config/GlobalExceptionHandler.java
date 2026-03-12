package com.example.rate_limiter_service.config;

import com.example.rate_limiter_service.dto.ErrorResponse;
import com.example.rate_limiter_service.exception.BucketOperationException;
import com.example.rate_limiter_service.exception.PolicyNotFoundException;
import com.example.rate_limiter_service.exception.RateLimitingFailureException;
import com.example.rate_limiter_service.exception.RateLimiterException;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Global exception handler for all REST endpoints.
 * Provides consistent error response format and appropriate HTTP status codes.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(PolicyNotFoundException.class)
    public ResponseEntity<ErrorResponse> handlePolicyNotFound(
            PolicyNotFoundException ex,
            HttpServletRequest request) {
        String requestId = UUID.randomUUID().toString();
        logger.warn("Policy not found: {} [requestId={}]", ex.getMessage(), requestId);

        ErrorResponse error = new ErrorResponse(
                OffsetDateTime.now(),
                HttpStatus.NOT_FOUND.value(),
                "Not Found",
                ex.getErrorCode(),
                ex.getMessage(),
                request.getRequestURI(),
                requestId
        );
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
    }

    @ExceptionHandler(BucketOperationException.class)
    public ResponseEntity<ErrorResponse> handleBucketOperationException(
            BucketOperationException ex,
            HttpServletRequest request) {
        String requestId = UUID.randomUUID().toString();
        logger.error("Bucket operation failed: {} [requestId={}]", ex.getMessage(), requestId, ex);

        ErrorResponse error = new ErrorResponse(
                OffsetDateTime.now(),
                HttpStatus.INTERNAL_SERVER_ERROR.value(),
                "Internal Server Error",
                ex.getErrorCode(),
                ex.getMessage(),
                request.getRequestURI(),
                requestId
        );
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
    }

    @ExceptionHandler(RateLimitingFailureException.class)
    public ResponseEntity<ErrorResponse> handleRateLimitingFailure(
            RateLimitingFailureException ex,
            HttpServletRequest request) {
        String requestId = UUID.randomUUID().toString();
        logger.error("Rate limiting failure [failOpen={}]: {} [requestId={}]",
                ex.isFailOpen(), ex.getMessage(), requestId, ex);

        HttpStatus status = ex.isFailOpen() ? HttpStatus.OK : HttpStatus.SERVICE_UNAVAILABLE;
        ErrorResponse error = new ErrorResponse(
                OffsetDateTime.now(),
                status.value(),
                status.getReasonPhrase(),
                ex.getErrorCode(),
                ex.getMessage(),
                request.getRequestURI(),
                requestId
        );
        return ResponseEntity.status(status).body(error);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidationException(
            MethodArgumentNotValidException ex,
            HttpServletRequest request) {
        String requestId = UUID.randomUUID().toString();
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .findFirst()
                .orElse("Validation failed");

        logger.warn("Validation error: {} [requestId={}]", message, requestId);

        ErrorResponse error = new ErrorResponse(
                OffsetDateTime.now(),
                HttpStatus.BAD_REQUEST.value(),
                "Bad Request",
                "VALIDATION_ERROR",
                message,
                request.getRequestURI(),
                requestId
        );
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGenericException(
            Exception ex,
            HttpServletRequest request) {
        String requestId = UUID.randomUUID().toString();
        logger.error("Unexpected error [requestId={}]", requestId, ex);

        ErrorResponse error = new ErrorResponse(
                OffsetDateTime.now(),
                HttpStatus.INTERNAL_SERVER_ERROR.value(),
                "Internal Server Error",
                "INTERNAL_ERROR",
                "An unexpected error occurred",
                request.getRequestURI(),
                requestId
        );
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
    }
}
