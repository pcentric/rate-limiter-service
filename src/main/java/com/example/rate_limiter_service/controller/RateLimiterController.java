package com.example.rate_limiter_service.controller;

import com.example.rate_limiter_service.dto.ErrorResponse;
import com.example.rate_limiter_service.dto.RateLimitCheckRequest;
import com.example.rate_limiter_service.dto.RateLimitCheckResponse;
import com.example.rate_limiter_service.service.RateLimiterService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller for rate limit check operations.
 * Provides a single endpoint to check if requests are allowed under configured policies.
 */
@RestController
@RequestMapping("/v1")
@Tag(name = "Rate Limiter", description = "Rate limit check and policy operations")
public class RateLimiterController {

    private final RateLimiterService rateLimiterService;

    public RateLimiterController(RateLimiterService rateLimiterService) {
        this.rateLimiterService = rateLimiterService;
    }

    /**
     * Check if a request is allowed under rate limit policy.
     *
     * This endpoint evaluates the incoming request against the configured rate limiting
     * policies for the tenant and returns whether the request should be allowed or denied.
     *
     * Policy resolution uses the following priority (most specific to least specific):
     * 1. Policy matching tenant + apiKey + routeKey
     * 2. Policy matching tenant + apiKey
     * 3. Policy matching tenant + routeKey
     * 4. Default policy for tenant
     *
     * @param request The rate limit check request with tenant, API key, route, and cost
     * @return Rate limit decision with remaining tokens and retry-after guidance
     */
    @PostMapping("/check")
    @Operation(
            summary = "Check rate limit",
            description = "Evaluate request against rate limiting policies and return allow/deny decision"
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Rate limit decision made successfully",
                    content = @Content(schema = @Schema(implementation = RateLimitCheckResponse.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid request parameters",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "No policy found for the given tenant/API key/route combination",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Internal server error during rate limit check",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))
            ),
            @ApiResponse(
                    responseCode = "503",
                    description = "Rate limiting service unavailable (fail-closed mode)",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))
            )
    })
    public ResponseEntity<RateLimitCheckResponse> check(
            @Valid @RequestBody RateLimitCheckRequest request) {
        RateLimitCheckResponse response = rateLimiterService.check(request);
        return ResponseEntity.ok(response);
    }
}