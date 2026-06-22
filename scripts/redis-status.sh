#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."

echo "Docker container status:"
docker compose ps

echo ""
echo "Key count on every node:"
echo -n "redis-node-1: "
docker exec redis-node-1 redis-cli DBSIZE 2>/dev/null || echo "Unavailable"

echo -n "redis-node-2: "
docker exec redis-node-2 redis-cli DBSIZE 2>/dev/null || echo "Unavailable"

echo -n "redis-node-3: "
docker exec redis-node-3 redis-cli DBSIZE 2>/dev/null || echo "Unavailable"
