#!/bin/bash
# Setup development environment

set -e

echo "=== Rate Limiter Service - Development Setup ==="
echo ""

# Check Java version
echo "Checking Java version..."
if ! command -v java &> /dev/null; then
    echo "❌ Java is not installed. Please install Java 17 or higher."
    exit 1
fi

JAVA_VERSION=$(java -version 2>&1 | grep 'version' | cut -d' ' -f3 | cut -d'.' -f1)
if [ "$JAVA_VERSION" -lt 17 ]; then
    echo "❌ Java 17+ is required. Current version: $JAVA_VERSION"
    exit 1
fi
echo "✓ Java version OK"
echo ""

# Check Docker
echo "Checking Docker..."
if ! command -v docker &> /dev/null; then
    echo "⚠ Docker not found. You can still run the app locally but PostgreSQL must be available."
else
    echo "✓ Docker installed"
fi
echo ""

# Start PostgreSQL (if Docker available)
if command -v docker &> /dev/null; then
    echo "Starting PostgreSQL container..."
    docker-compose up -d postgres || echo "⚠ Could not start PostgreSQL container"
    sleep 3
fi
echo ""

# Build project
echo "Building project with Maven..."
if command -v mvn &> /dev/null; then
    mvn clean install
elif [ -f "mvnw" ]; then
    ./mvnw clean install
else
    echo "❌ Maven not found and mvnw wrapper not available"
    exit 1
fi
echo "✓ Build successful"
echo ""

echo "=== Setup Complete ==="
echo ""
echo "Next steps:"
echo "1. Configure database if needed: src/main/resources/application-dev.yml"
echo "2. Start the application: ./scripts/start-dev.sh"
echo "3. Access Swagger UI: http://localhost:8080/swagger-ui.html"
echo ""
