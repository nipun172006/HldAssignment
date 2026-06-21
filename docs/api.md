# API

Base URL for local development:

```text
http://127.0.0.1:8000
```

## Health

```http
GET /health
```

Returns service and database health.

## Suggestions

```http
GET /suggest?q=<prefix>&ranking=overall
GET /suggest?q=<prefix>&ranking=trending
```

`ranking` is optional and defaults to `overall`.

Response:

```json
{
  "prefix": "iph",
  "ranking": "overall",
  "suggestions": [
    {
      "query": "iphone",
      "count": 974773
    }
  ],
  "source": "database"
}
```

`source` is `database` or `cache`.

Validation errors return HTTP 400 with:

```json
{
  "code": "INVALID_PREFIX",
  "message": "Prefix is invalid.",
  "path": "/suggest",
  "timestamp": "2026-06-21T00:00:00Z"
}
```

## Search Submit

```http
POST /search
Content-Type: application/json
```

Request:

```json
{
  "query": "iphone 15"
}
```

Response:

```json
{
  "message": "Searched"
}
```

The event is accepted into an in-memory batch. It becomes visible in SQLite-backed suggestions after a flush.

## Global Trending

```http
GET /trending?limit=10
```

`limit` defaults to 10 and must be between 1 and 20.

Response:

```json
{
  "suggestions": [
    {
      "query": "iphone",
      "totalCount": 974773,
      "recentCount": 12,
      "score": 18.55
    }
  ],
  "source": "database"
}
```

## Metrics

```http
GET /metrics
```

Includes:

- Suggestion request counts
- Overall and trending request counts
- Global trending request count
- Cache hits, misses, hit rate, expirations, evictions, sets
- Per-node cache statistics
- Database suggestion reads and trending database reads
- Search events accepted and pending
- Successful and failed batch flushes
- Persisted events, aggregated query updates, writes avoided, and write-reduction percentage
- Invalidation success/failure counts and physical entries removed
- Average, p95, maximum, and sample count for suggestion latency

Database-write metrics are logical application updates, not low-level SQLite page writes.

## Cache Debug

```http
GET /cache/debug?prefix=<prefix>&ranking=overall
GET /cache/debug?prefix=<prefix>&ranking=trending
```

Returns the normalized prefix, cache key, owning logical cache node, hit/miss status, TTL remaining, cached item count, and node statistics.

## Development Batch Endpoints

```http
POST /admin/batch/flush
GET /admin/batch/status
```

These endpoints exist for local deterministic demonstrations.

## Development Invalidation Status

```http
GET /admin/cache/invalidation/status
```

Shows post-commit invalidation counters and the last failure if one occurred.
