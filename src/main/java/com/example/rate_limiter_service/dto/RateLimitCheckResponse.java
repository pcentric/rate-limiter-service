package com.example.rate_limiter_service.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

/**
 * Response containing the rate limit decision and state information.
 * Clients should respect the retryAfterMs value when making subsequent requests.
 */
@Schema(name = "RateLimitCheckResponse", description = "Rate limit check decision")
public record RateLimitCheckResponse(
        @Schema(description = "Whether the request is allowed (true) or should be denied (false)", example = "true")
        boolean allowed,

        @Schema(description = "Burst capacity configured for the applicable policy", example = "100.0")
        BigDecimal limit,

        @Schema(description = "Remaining tokens after this request", example = "45.5")
        BigDecimal remaining,

        @Schema(description = "Milliseconds to wait before retrying if denied (0 if allowed)", example = "0")
        long retryAfterMs
) {
}