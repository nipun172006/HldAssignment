# Architecture

## Scope

This implementation is a local Search Typeahead system built with the technologies used in the assignment foundation:

- Java 23 and Spring Boot
- SQLite through direct JDBC
- React and Vite
- In-memory batching
- Three standalone Redis cache nodes

No external cache, queue, cloud service, ORM, or machine-learning ranking model is used.

## Main Components

```text
React UI
  |
  v
Spring Boot controllers
  |
  +--> SuggestionService
  |       |
  |       +--> DistributedSuggestionCache
  |       |       |
  |       |       +--> [Redis Node 1 (6379)]
  |       |       +--> [Redis Node 2 (6380)]
  |       |       +--> [Redis Node 3 (6381)]
  |       +--> SuggestionRepository
  |
  +--> SearchService
  |       |
  |       +--> SearchEventBuffer
  |       +--> BatchWriter
  |               |
  |               +--> SearchBatchRepository
  |               +--> SuggestionCacheInvalidationListener
  |
  +--> GlobalTrendingService
  +--> ApplicationMetricsService
```

## Data Model

`queries` stores one row per normalized query:

```text
query, normalized_query, total_count
```

`recent_query_counts` stores hourly UTC activity:

```text
normalized_query, bucket_start, count
```

`queries.total_count` supports overall ranking. `recent_query_counts` supports rolling 24-hour trending ranking.

## Read Path

For `/suggest`, the backend normalizes the prefix, parses the ranking mode, builds a deterministic cache key, and looks up the logical cache. A miss reads SQLite through a parameterized repository query, then stores the result in cache.

Overall ranking sorts by `total_count DESC, normalized_query ASC`.

Trending ranking reads both historical candidates and recent candidates, merges them by normalized query, calculates:

```text
score = log1p(total_count) + recencyWeight * log1p(recent_count)
```

and sorts by score descending, then normalized query ascending.

## Write Path

`POST /search` validates and normalizes the query, then adds it to an in-memory aggregate buffer. The batch writer flushes by size, time, manual call, and graceful shutdown. A flush writes one transaction that updates both historical and recent counts.

After commit, the invalidation listener removes affected overall keys, affected trending keys, and the global trending key. Before commit, cached data may remain stale by design.

The cache layer uses three independent, standalone Redis cache nodes running via Docker Compose on ports 6379, 6380, and 6381. Keys are routed across these three separate Redis servers using SHA-256 consistent hashing and virtual nodes implemented within the application. The application does not use Redis Cluster, Sentinel, or replication. Redis natively handles TTL expiry and LRU eviction based on a `maxmemory` policy.

If a Redis node becomes unreachable or connection errors occur, the cache layer gracefully catches the failure and falls back to SQLite, treating the lookup as a cache miss, thereby ensuring system availability.

This mirrors the taught HLD ideas by demonstrating client-side consistent hashing across multiple distinct storage backends.

## Consistency

The system is eventually consistent before batch flush. After a successful commit, affected cache entries are invalidated so the next read refreshes from SQLite. Failed flushes merge events back into memory and do not trigger invalidation.

## Frontend

The React UI calls the backend with browser `fetch`, uses 300 ms debouncing for suggestions, cancels stale requests with `AbortController`, supports overall/trending ranking, and displays global trending results.
