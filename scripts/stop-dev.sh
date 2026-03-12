#!/bin/bash
# Stop development environment

echo "=== Stopping Rate Limiter Service ==="
echo ""

# Stop containers if Docker available
if command -v docker &> /dev/null; then
    echo "Stopping Docker containers..."
    docker-compose down || true
    echo "✓ Containers stopped"
else
    echo "⚠ Docker not available"
fi

echo ""
echo "Development environment stopped."
