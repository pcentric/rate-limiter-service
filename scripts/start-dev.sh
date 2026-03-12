#!/bin/bash
# Start development environment

set -e

echo "=== Starting Rate Limiter Service ==="
echo ""

# Ensure PostgreSQL is running
if command -v docker &> /dev/null; then
    echo "Ensuring PostgreSQL is running..."
    docker-compose up -d postgres
    sleep 3
    echo "✓ PostgreSQL started"
else
    echo "⚠ Docker not available. Ensure PostgreSQL is running on localhost:5432"
fi
echo ""

# Start application
echo "Starting Spring Boot application..."
echo "Application will be available at: http://localhost:8080"
echo "Swagger UI: http://localhost:8080/swagger-ui.html"
echo "Health: http://localhost:8080/actuator/health"
echo "Metrics: http://localhost:8080/actuator/prometheus"
echo ""
echo "Press Ctrl+C to stop"
echo ""

SPRING_PROFILES_ACTIVE=dev mvn spring-boot:run
