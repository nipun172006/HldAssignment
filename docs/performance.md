# Performance

## Read Performance

The first request for a prefix is a cold cache request and reads SQLite. Later requests for the same normalized prefix and ranking use cache-aside and return from the responsible logical cache node until TTL expiry or targeted invalidation.

The cache benchmark script measures this locally:

```bash
BASE_URL=http://127.0.0.1:8000 PREFIX=iph RANKING=overall REQUESTS=25 scripts/cache-benchmark.sh
```

The script reports cold latency, warm average latency, average latency, p95 latency, cache hits, cache misses, and hit rate from `/metrics`.

## Write Performance

`POST /search` accepts events into memory and returns quickly. The batch writer aggregates repeated normalized queries and writes fewer logical updates during flush.

The batch demo script measures write reduction:

```bash
BASE_URL=http://127.0.0.1:8000 QUERY="batch demo query" EVENTS=20 scripts/batch-write-demo.sh
```

For 20 identical events, the expected logical update count is 1 and the expected writes avoided count is 19.

## Trending Performance

Trending reads use a candidate strategy rather than scanning every possible prefix result in application code. The repository reads historical candidates and recent candidates from SQLite, the service merges and ranks them, and the final response is limited to 10 for prefix suggestions or 20 for global trending cache storage.

## Metrics Note

Database write metrics in `/metrics` are logical application updates, not low-level SQLite page writes. This is the right level for the HLD assignment because the design goal is to show event aggregation and write reduction.
