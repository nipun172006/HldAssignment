#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/.."

echo "Stopping Redis standalone nodes..."
docker compose stop redis-node-1 redis-node-2 redis-node-3
# We are intentionally not using `docker compose down -v` to keep the image and just stop the containers
echo "Nodes stopped."
