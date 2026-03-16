# Multi-stage build for optimized Docker image
# Stage 1: Build using Maven — uses image with Java 17 + Maven pre-installed (supports arm64 + amd64)
FROM maven:3.9-eclipse-temurin-17 AS builder

WORKDIR /app

# Copy POM and source code
COPY pom.xml .
COPY src ./src

# Build application
RUN mvn clean package -DskipTests

# Stage 2: Runtime — jammy (Ubuntu 22.04) supports arm64 + amd64
FROM eclipse-temurin:17-jre-jammy

WORKDIR /app

# Install curl for health checks
RUN apt-get update && apt-get install -y --no-install-recommends curl && rm -rf /var/lib/apt/lists/*

# Copy JAR from builder
COPY --from=builder /app/target/rate-limiter-service-*.jar app.jar

# Create non-root user for security
RUN groupadd -g 1000 appuser && useradd -u 1000 -g appuser -s /bin/sh appuser
USER appuser

# Health check
HEALTHCHECK --interval=30s --timeout=3s --start-period=10s --retries=3 \
    CMD curl -f http://localhost:8080/actuator/health/live || exit 1

# Expose port
EXPOSE 8080

# Run application
ENTRYPOINT ["java", "-jar", "app.jar"]
