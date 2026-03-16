#!/bin/bash
# deploy.sh — Pull latest code and redeploy the production stack
# Usage: ./scripts/deploy.sh
# Run from the project root on the VPS

set -euo pipefail

PROJECT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$PROJECT_DIR"

echo "=== Rate Limiter Service — Production Deploy ==="
echo "Timestamp: $(date -u '+%Y-%m-%dT%H:%M:%SZ')"
echo ""

# Verify .env exists
if [ ! -f .env ]; then
    echo "ERROR: .env file not found in $PROJECT_DIR"
    echo "Copy .env.prod.example to .env and fill in your values first."
    exit 1
fi

# Pull latest code
echo "[1/5] Pulling latest code..."
git pull origin main
echo ""

# Build new image
echo "[2/5] Building Docker image..."
docker compose -f docker-compose.prod.yml --env-file .env build --no-cache rate-limiter
echo ""

# Apply rolling update — bring up new container, keep postgres running
echo "[3/5] Starting updated services..."
docker compose -f docker-compose.prod.yml --env-file .env up -d --remove-orphans
echo ""

# Wait for health check
echo "[4/5] Waiting for health check..."
MAX_WAIT=90
ELAPSED=0
until curl -sf http://localhost:8080/actuator/health/live > /dev/null 2>&1; do
    if [ $ELAPSED -ge $MAX_WAIT ]; then
        echo "ERROR: Service did not become healthy within ${MAX_WAIT}s"
        docker compose -f docker-compose.prod.yml logs --tail=50 rate-limiter
        exit 1
    fi
    sleep 5
    ELAPSED=$((ELAPSED + 5))
    echo "  ...waiting (${ELAPSED}s)"
done
echo ""

# Prune old images to save disk space
echo "[5/5] Cleaning up old images..."
docker image prune -f
echo ""

echo "=== Deploy complete ==="
echo "Service: https://YOUR_DOMAIN.com"
echo "Health:  https://YOUR_DOMAIN.com/actuator/health"
echo "Swagger: https://YOUR_DOMAIN.com/swagger-ui.html"
