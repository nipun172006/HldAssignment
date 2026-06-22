#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."

echo "Redis Demo"
echo "=========="
echo "Writing test prefixes directly to nodes:"
docker exec redis-node-1 redis-cli SET "test:a" "value_a" > /dev/null
docker exec redis-node-2 redis-cli SET "test:b" "value_b" > /dev/null
docker exec redis-node-3 redis-cli SET "test:c" "value_c" > /dev/null

echo "Keys on node 1:"
docker exec redis-node-1 redis-cli KEYS "test:*"
echo "Keys on node 2:"
docker exec redis-node-2 redis-cli KEYS "test:*"
echo "Keys on node 3:"
docker exec redis-node-3 redis-cli KEYS "test:*"

echo "Cleaning up test keys:"
docker exec redis-node-1 redis-cli DEL "test:a" > /dev/null
docker exec redis-node-2 redis-cli DEL "test:b" > /dev/null
docker exec redis-node-3 redis-cli DEL "test:c" > /dev/null
echo "Done."
