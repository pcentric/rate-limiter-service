package com.example.rate_limiter_service.model;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record Bucket(
        String bucketKey,
        BigDecimal tokens,
        OffsetDateTime lastRefillAt
) {
}