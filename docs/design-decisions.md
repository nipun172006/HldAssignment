# Design Decisions

## Java And Direct JDBC

The backend uses Java/Spring Boot and direct JDBC because the assignment foundation requires Java and because direct SQL keeps the database behavior visible. An ORM is deliberately avoided.

## SQLite For Local Storage

SQLite is enough for the local 120,000-query assignment dataset and makes the project runnable without extra infrastructure. The production HLD discussion can still mention sharding or larger storage systems, but the implementation remains local and course-aligned.

## Cache-Aside

Suggestion reads use cache-aside because it is one of the core caching patterns from the notes: read cache first, read the backing store on miss, then populate the cache. Empty result sets are cached too.

## Logical Cache Nodes

The project uses three in-process logical cache nodes to demonstrate distributed cache ownership without installing Redis or Memcached. Each node owns independent storage and stats. Consistent hashing and virtual nodes show how key ownership changes when nodes change.

## Batch Writes

Search submissions are buffered and aggregated before database writes. This directly demonstrates the typeahead write-reduction idea: many user events can become fewer logical database updates.

## Post-Commit Invalidation

Cache invalidation happens only after a successful SQLite transaction. This avoids deleting valid cached results after a failed write. The listener removes affected overall and trending prefix keys plus the global trending key.

## Trending Formula

Trending ranking uses an explainable formula:

```text
log1p(total_count) + recencyWeight * log1p(recent_count)
```

This keeps old popular queries strong while allowing recent activity to lift newly active queries. It is deterministic and testable, and it avoids out-of-scope machine-learning ranking.

## Metrics

Metrics are in-memory process metrics suitable for local demonstrations. Latency samples are bounded by configuration so the endpoint does not grow memory forever.

## Frontend

The frontend uses React hooks and browser `fetch`. It avoids extra state libraries, component libraries, CSS frameworks, and Axios to keep the assignment simple and inspectable.
