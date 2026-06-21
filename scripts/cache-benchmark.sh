#!/usr/bin/env bash
set -euo pipefail

BASE_URL="${BASE_URL:-http://127.0.0.1:8000}"
PREFIX="${PREFIX:-iph}"
RANKING="${RANKING:-overall}"
REQUESTS="${REQUESTS:-25}"

tmp="$(mktemp)"
trap 'rm -f "$tmp"' EXIT

echo "Cache benchmark"
echo "URL: $BASE_URL/suggest?q=$PREFIX&ranking=$RANKING"
echo "Requests: $REQUESTS"

for i in $(seq 1 "$REQUESTS"); do
  elapsed="$(
    curl -sS -o /dev/null -w '%{time_total}' \
      "$BASE_URL/suggest?q=$PREFIX&ranking=$RANKING"
  )"
  awk -v seconds="$elapsed" 'BEGIN { printf "%.3f\n", seconds * 1000 }' >> "$tmp"
done

cold="$(head -n 1 "$tmp")"
warm="$(tail -n +2 "$tmp" | awk 'NR == 1 { min = max = $1 } { sum += $1; if ($1 < min) min = $1; if ($1 > max) max = $1 } END { if (NR == 0) print "0.000"; else printf "%.3f", sum / NR }')"
average="$(awk '{ sum += $1 } END { if (NR == 0) print "0.000"; else printf "%.3f", sum / NR }' "$tmp")"
p95="$(sort -n "$tmp" | awk -v count="$REQUESTS" 'BEGIN { rank = int(count * 0.95); if (rank < 1) rank = 1 } NR == rank { printf "%.3f", $1 }')"

metrics="$(curl -sS "$BASE_URL/metrics")"
cache_hits="$(printf '%s' "$metrics" | sed -n 's/.*"cacheHits":\([0-9]*\).*/\1/p')"
cache_misses="$(printf '%s' "$metrics" | sed -n 's/.*"cacheMisses":\([0-9]*\).*/\1/p')"
hit_rate="$(printf '%s' "$metrics" | sed -n 's/.*"cacheHitRate":\([0-9.]*\).*/\1/p')"

echo "Cold request latency ms: $cold"
echo "Warm average latency ms: $warm"
echo "Average latency ms: $average"
echo "p95 latency ms: $p95"
echo "Cache hits: ${cache_hits:-unavailable}"
echo "Cache misses: ${cache_misses:-unavailable}"
echo "Cache hit rate percent: ${hit_rate:-unavailable}"
