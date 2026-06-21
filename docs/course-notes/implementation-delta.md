# Implementation Delta

This is the main decision report for the next coding phase.

## Keep Unchanged

- Java 23, Spring Boot, Maven, React, and Vite.
- SQLite through direct JDBC for the local assignment.
- WAL mode, explicit transactions, prepared statements, and separate short-lived connections.
- `queries` table with unique `normalized_query` and `total_count`.
- `recent_query_counts` table for future recency tracking.
- Prefix index on `queries(normalized_query)`.
- Central `QueryNormalizer`.
- CSV dataset loader with duplicate aggregation, replace/add modes, JDBC batching, and transaction rollback.
- Backend tests for health, schema, database verification, dataset loading/generation, and normalization.

## Keep But Explain Better

- SQLite is a local primary data store, not the production-scale distributed storage design from the typeahead case study.
- Indexed SQL prefix lookup is a practical assignment implementation, while the course production design frames the optimized solution as prefix-to-top-k storage/cache.
- The synthetic 120,000-row dataset is good for development and testing, but final submission still needs an open-source dataset source or instructor-accepted dataset explanation.
- Hourly recent buckets are compatible with the notes, but final docs should explain them as an implementation of recent-window ranking.
- Cache, batch, trending, and metrics configuration properties are only placeholders until code exists.

## Modify Before The Suggestion API

No blocking repair is required before implementing `GET /suggest`.

The existing schema, normalization, dataset, and prefix index are sufficient for a correct first suggestion implementation. Any changes in the next phase should be new suggestion-specific code and tests, not a rewrite of the foundation.

## Modify Later

| Future change | Current behavior | Problem | Course-note evidence | Required correction | Files likely affected | Risk | Required test changes |
|---|---|---|---|---|---|---|---|
| Add `POST /search` | No search endpoint exists | Counts cannot change at runtime | Assignment requires search API and count updates | Add search controller/service/write model | New backend search package | Medium | Insert/increment/validation tests |
| Add runtime batch writer | Offline loader batches only | Does not satisfy search-event batching | Assignment asks runtime buffer and flush | Add thread-safe aggregator and flusher | New batch/search services | Medium-high | Size/time/graceful shutdown/failure tests |
| Add logical distributed cache | Config only | No cache behavior | Assignment requires distributed cache layer | Add cache nodes, cache-aside, TTL, LRU | New cache package | Medium | Hit/miss/TTL/LRU tests |
| Add consistent hashing | Config only | No node ownership | Assignment requires prefix owner by hash | Add hash ring and debug output | Cache package and debug controller | Medium | Determinism/remapping tests |
| Add trending ranking | Schema only | No recency boost | Assignment bonus requires recency-aware ranking | Add recent-count aggregation and scoring | Suggest/search services | Medium | Ranking/window tests |
| Add metrics | Config only | No performance evidence | Assignment requires latency, hit rate, DB reads/writes | Add counters and latency samples | Metrics package and scripts | Medium | Metrics and percentile tests |
| Add final UI | Health UI only | No typeahead experience | Assignment requires search input/dropdown | Add React typeahead/search UI | Frontend source | Medium | Component/manual browser tests |

## Remove

Nothing should be removed. No implemented feature conflicts with the notes.

## Planned Architecture Confirmed

- Count-based typeahead suggestions.
- Case-insensitive normalized query storage.
- Prefix-matching lookup.
- Cache-aside prefix-result caching.
- Multiple logical cache nodes.
- Consistent hashing for prefix-to-node routing.
- TTL for eventual freshness.
- LRU for bounded cache eviction.
- Affected-prefix invalidation after committed writes.
- Recent-window ranking through bucketed recent counts.
- Runtime search-event aggregation for batch writes.
- Metrics for latency, cache hits, DB reads, and DB writes.

## Planned Architecture Rejected

- Rewriting the backend in Python.
- Replacing SQLite before basic suggestions.
- Requiring Redis, Kafka, Elasticsearch, Kubernetes, or real distributed infrastructure for the local assignment.
- Building a trie as the primary local data structure.
- Treating sampling as required. It is a production write-reduction option, but assignment explicitly accepts batching.

## Not Answered By The Notes

- Exact Java package layout.
- Exact JSON response shapes beyond endpoint intent.
- Exact scoring formula for trending.
- Exact TTL seconds, cache capacity, batch size, and p95 sample size.
- Exact frontend component structure.
- Exact source dataset to use.

## Final Course-Aligned Architecture

Use the existing Java/Spring Boot backend and SQLite database. Store every normalized query once with an all-time count. Implement `GET /suggest` with normalized prefix matching and count-descending ranking over the indexed local table. Add a cache-aside layer that stores prefix-to-suggestions results across multiple logical in-memory nodes routed by consistent hashing. Use TTL and LRU for freshness and capacity. Add `POST /search` later with a thread-safe aggregated buffer that periodically or size-threshold flushes increments to `queries` and `recent_query_counts`. Add recency-aware ranking by combining all-time count with recent bucket counts. Add metrics and a React UI to demonstrate latency, cache hit rate, DB read/write counts, batching reduction, and user-facing typeahead behavior.

This balances the rubric, the course concepts, local practicality, Java explainability, and avoidance of unnecessary infrastructure.

## Exact Next Coding Phase

Implement basic suggestion repository and `GET /suggest`.

Justification:

- The database/schema foundation does not need repair.
- The next unimplemented rubric item is the basic suggestion API.
- The course notes require prefix correctness and count ranking before cache, trending, or batch-write enhancements can be demonstrated.
- The existing prefix index, `total_count`, and normalizer are exactly the prerequisites for this phase.
- Cache, hashing, search writes, batching, trending, metrics, and UI should remain later phases.
