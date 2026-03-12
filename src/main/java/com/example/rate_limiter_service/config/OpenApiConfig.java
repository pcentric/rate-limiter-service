package com.example.rate_limiter_service.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * OpenAPI (Swagger) configuration for API documentation.
 * Generates interactive API documentation at /swagger-ui.html
 */
@Configuration
@ConditionalOnProperty(name = "springdoc.api-docs.enabled", havingValue = "true", matchIfMissing = true)
public class OpenApiConfig {

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Rate Limiter Service API")
                        .version("1.0.0")
                        .description("""
                                Enterprise-grade token bucket rate limiter service.

                                Features:
                                - Multi-tenant token bucket rate limiting
                                - Policy-based rate limit configuration
                                - Per-tenant, per-API-key, and per-route rate limiting
                                - Fail-safe configuration (fail-open/fail-closed)
                                - Comprehensive decision logging

                                **Endpoint**: POST /v1/check

                                Supports rate limiting for API gateway, microservice protection, and multi-tenant applications.
                                """)
                        .contact(new Contact()
                                .name("Engineering Team")
                                .url("https://github.com/your-org/rate-limiter-service"))
                        .license(new License()
                                .name("MIT")
                                .url("https://opensource.org/licenses/MIT")))
                .servers(List.of(
                        new Server()
                                .url("http://localhost:8080")
                                .description("Development Server"),
                        new Server()
                                .url("https://api.production.example.com")
                                .description("Production Server")
                ));
    }
}
