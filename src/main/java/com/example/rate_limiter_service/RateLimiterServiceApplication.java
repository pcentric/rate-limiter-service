package com.example.rate_limiter_service;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * Spring Boot application for enterprise-grade token bucket rate limiting service.
 * Features:
 * - Multi-tenant rate limiting with policy resolution
 * - Token bucket algorithm with database-backed state
 * - Comprehensive logging, metrics, and health checks
 * - Fail-safe configuration for operational resilience
 */
@SpringBootApplication
@EnableAsync
public class RateLimiterServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(RateLimiterServiceApplication.class, args);
	}

}
