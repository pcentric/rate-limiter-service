package com.example.rate_limiter_service.controller;

import com.example.rate_limiter_service.dto.RateLimitCheckRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Integration tests for RateLimiterController using TestContainers.
 * Tests full request/response cycle with real PostgreSQL database.
 */
@SpringBootTest
@Testcontainers
@ActiveProfiles("test")
class RateLimiterControllerIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15-alpine")
            .withDatabaseName("ratelimiter")
            .withUsername("postgres")
            .withPassword("postgres");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        // Set datasource properties for testcontainers
        System.setProperty("spring.datasource.url", postgres.getJdbcUrl());
        System.setProperty("spring.datasource.username", postgres.getUsername());
        System.setProperty("spring.datasource.password", postgres.getPassword());
    }

    @Test
    void testCheckEndpointAllowed() throws Exception {
        // Arrange
        RateLimitCheckRequest request = new RateLimitCheckRequest(
                "tenant1",
                "api-key-premium-1",
                "GET:/v1/orders",
                BigDecimal.ONE
        );

        // Act & Assert
        mockMvc.perform(post("/v1/check")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.allowed").value(true))
                .andExpect(jsonPath("$.limit").exists())
                .andExpect(jsonPath("$.remaining").exists())
                .andExpect(jsonPath("$.retryAfterMs").value(0));
    }

    @Test
    void testCheckEndpointMissingPolicy() throws Exception {
        // Arrange
        RateLimitCheckRequest request = new RateLimitCheckRequest(
                "unknown-tenant-12345",
                "api-key-unknown",
                "GET:/v1/unknown",
                BigDecimal.ONE
        );

        // Act & Assert
        mockMvc.perform(post("/v1/check")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("POLICY_NOT_FOUND"));
    }

    @Test
    void testCheckEndpointInvalidRequest() throws Exception {
        // Arrange: Missing required field
        String invalidRequest = """
                {
                    "tenantId": "tenant1",
                    "apiKey": "api-key-1"
                }
                """;

        // Act & Assert
        mockMvc.perform(post("/v1/check")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidRequest))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("VALIDATION_ERROR"));
    }

    @Test
    void testCheckEndpointRepeatedRequests() throws Exception {
        // Arrange
        RateLimitCheckRequest request = new RateLimitCheckRequest(
                "tenant1",
                "api-key-standard-1",
                "POST:/v1/orders",
                BigDecimal.valueOf(5)
        );

        // Act: Make first request
        mockMvc.perform(post("/v1/check")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.allowed").value(true));

        // Act: Make second request (should still be allowed until rate limit hit)
        mockMvc.perform(post("/v1/check")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.allowed").exists()); // May be allowed or denied depending on rate
    }

    @Test
    void testHealthCheckEndpoint() throws Exception {
        mockMvc.perform(post("/actuator/health/live"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void testMetricsEndpoint() throws Exception {
        mockMvc.perform(post("/actuator/prometheus"))
                .andExpect(status().isOk());
    }
}
