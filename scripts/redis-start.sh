#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/.."

echo "Starting Redis standalone nodes..."
docker compose up -d

echo "Waiting for health checks..."
sleep 2

# Check health of all nodes
for i in 1 2 3; do
  STATUS=$(docker inspect --format='{{json .State.Health.Status}}' redis-node-$i 2>/dev/null || echo '"unknown"')
  while [ "$STATUS" != '"healthy"' ]; do
    echo "redis-node-$i is $STATUS. Waiting..."
    sleep 2
    STATUS=$(docker inspect --format='{{json .State.Health.Status}}' redis-node-$i 2>/dev/null || echo '"unknown"')
  done
  echo "redis-node-$i is healthy."
done

echo "Running PING against all nodes:"
docker exec redis-node-1 redis-cli ping
docker exec redis-node-2 redis-cli ping
docker exec redis-node-3 redis-cli ping

echo "All nodes started successfully."
