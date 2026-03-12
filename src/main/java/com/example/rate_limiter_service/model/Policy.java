package com.example.rate_limiter_service.model;

import java.math.BigDecimal;

public record Policy(
        Long id,
        String tenantId,
        String apiKey,
        String routeKey,
        String algorithm,
        BigDecimal ratePerSec,
        BigDecimal burstCapacity,
        Boolean enabled,
        Integer priority
) {
}