#!/usr/bin/env bash
set -euo pipefail

BASE_URL="${BASE_URL:-http://127.0.0.1:8000}"
QUERY="${QUERY:-batch demo query}"
EVENTS="${EVENTS:-20}"

echo "Batch-write demo"
echo "Query: $QUERY"
echo "Events: $EVENTS"

for _ in $(seq 1 "$EVENTS"); do
  curl -sS -o /dev/null -X POST "$BASE_URL/search" \
    -H 'Content-Type: application/json' \
    -d "{\"query\":\"$QUERY\"}"
done

echo "Flush result:"
curl -sS -X POST "$BASE_URL/admin/batch/flush"
echo
echo "Batch status:"
curl -sS "$BASE_URL/admin/batch/status"
echo
