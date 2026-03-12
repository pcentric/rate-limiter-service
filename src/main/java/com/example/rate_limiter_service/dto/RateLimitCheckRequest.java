package com.example.rate_limiter_service.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

/**
 * Request to check if a request should be rate limited.
 * All fields are required and used for policy resolution.
 */
@Schema(name = "RateLimitCheckRequest", description = "Rate limit check request")
public record RateLimitCheckRequest(
        @NotBlank
        @Schema(description = "Unique tenant identifier", example = "tenant1")
        String tenantId,

        @NotBlank
        @Schema(description = "API key of the client making the request", example = "api-key-premium-1")
        String apiKey,

        @NotBlank
        @Schema(description = "Route key identifying the endpoint (method:path)", example = "POST:/v1/orders")
        String routeKey,

        @NotNull
        @Positive
        @Schema(description = "Token cost of this request (usually 1)", example = "1.0")
        BigDecimal cost
) {
}