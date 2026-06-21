# Architecture Review

Reviewed on 2026-06-21 against all internal course-note pages discovered from the index.

## Planned Decision Classification

| Planned decision | Classification | Notes |
|---|---|---|
| Backend: Java + Spring Boot | Not mentioned but acceptable | Notes do not mandate Python or any backend framework. |
| Frontend: React + Vite | Not mentioned but acceptable | Satisfies local UI requirement. |
| Local storage: SQLite through direct JDBC | Compatible with taught concepts | SQL is acceptable locally; explain production scaling limits. |
| Query lookup: indexed normalized-query prefix range query | Reasonable implementation detail | Not the production case-study storage model, but valid for local 100k+ assignment. |
| Historical rank: `total_count DESC` | Directly taught | Typeahead suggestions are ranked by search frequency. |
| Recent activity: hourly UTC buckets | Compatible with taught concepts | Notes discuss daily/weekly/recent counts and decay; hourly is an implementation choice. |
| Trending score: historical count plus recent count | Directly taught | Assignment asks to mix overall popularity and recency. |
| Multiple logical in-memory cache nodes | Compatible with taught concepts | Demonstrates distributed cache without requiring real Redis cluster. |
| Cache-aside strategy | Directly taught | Read checks cache, miss computes/fetches, then stores. |
| Cache routing: consistent hashing | Directly taught | Assignment explicitly requires consistent hashing for cache owner. |
| Stable hash: SHA-256 | Reasonable implementation detail | Hash choice is not prescribed; stable deterministic hash is appropriate. |
| Virtual nodes | Compatible with taught concepts | Consistent hashing is taught. Virtual nodes are a standard balancing detail, but not a core assignment demand. |
| Cache expiry: TTL | Directly taught | TTL provides eventual consistency. |
| Cache eviction: bounded LRU | Directly taught | LRU is taught and recommended as a good default. |
| Invalidation: affected prefixes after successful writes | Directly taught | Typeahead continuation says only prefixes of the searched query are affected. |
| Runtime writes: thread-safe aggregated buffer | Directly taught | Batching is explicitly required for bonus. |
| Flush by threshold or time interval | Directly taught | Assignment asks for both periodic and size-based flush. |
| Metrics: hit rate, DB reads/writes, average/p95 latency | Directly taught | Assignment asks for these performance signals. |

## Explicit Answers

1. Do the typeahead notes use a trie?
   Yes. They introduce a trie as Approach 1, then show the expensive subtree-search problem and the top-k-at-node optimization.

2. Do they use a database range query?
   No. The course notes do not present SQL range lookup as the production typeahead design.

3. Do they precompute prefix-to-suggestion mappings?
   Yes. The optimized HLD framing is effectively prefix key to top-k suggestions.

4. Do they precompute the top suggestions for each prefix?
   Yes. The notes describe a Top Suggestions DB/cache where each supported prefix stores top suggestions.

5. Do they recommend SQL or NoSQL?
   They do not mandate a single database for the assignment. The typeahead case study discusses key-value/cache-like systems for production prefix lookups, while the SQL/NoSQL note says relational databases are the default unless scale or access patterns justify NoSQL.

6. What database or storage model is discussed?
   The typeahead notes discuss a Search Frequency DB for query counts and a Top Suggestions DB/cache for prefix-to-top-k lookup. Redis, Memcached, DynamoDB-like systems are named as examples, not assignment requirements.

7. How are query frequencies updated?
   `log_search(search_query)` increments the frequency count. Then affected prefixes of that query can be updated in the top-suggestions layer.

8. Are updates synchronous or asynchronous?
   The notes allow eventual consistency. Search frequency may be updated first, and top suggestions can lag through batching or thresholds.

9. Is caching used?
   Yes. The assignment explicitly requires a cache layer and the notes emphasize caching for low-latency reads.

10. What is cached?
    Suggestion results for prefix keys: prefix to top suggestions.

11. How is cache invalidation handled?
    The assignment asks for expiration and invalidation. Course caching notes teach TTL and write-around/cache-aside patterns. Typeahead notes say only prefixes of the searched query are affected by a count update.

12. Is consistent hashing used for cache routing?
    Yes. The assignment requires consistent hashing to decide which logical cache node owns a prefix key.

13. Are virtual nodes taught?
    The course page teaches consistent hashing and sharded routing. Virtual nodes are not central in the assignment text; using them is a compatible implementation detail, not a rubric requirement by itself.

14. Which cache eviction policies are taught?
    TTL is taught as invalidation and sometimes eviction-like behavior. LRU, FIFO, LIFO, LFU, and MRU are discussed as eviction policies.

15. Is LRU appropriate?
    Yes. The caching notes explicitly favor LRU as a broadly useful default.

16. What consistency model is discussed?
    Typeahead accepts stale reads. Cache TTL and batching provide eventual consistency. Immediate consistency is not required for suggestions.

17. How should trending or recent popularity be handled?
    Maintain recent counters or apply decay to historical counts. Merge/rank all-time and recent popularity so temporary trends can rise and later fade.

18. Are hourly buckets compatible with the notes?
    Yes. The notes mention recent windows such as day/week counts and decay. Hourly UTC buckets are a finer implementation detail.

19. Is an indexed SQL prefix lookup acceptable for this assignment even if the production design uses another structure?
    Yes. It is acceptable for a local 100,000+ row Java assignment if the final architecture explains the production alternative and the cache layer demonstrates the taught prefix-result caching behavior.

20. Which production ideas should be explained but not implemented?
    Real distributed database clusters, Redis/Memcached deployment, DynamoDB, Kafka, Kubernetes, Elasticsearch, personalization, typo correction, geo-specific suggestions, sampling at production scale, and full LSM/Bloom-filter internals should be explained only if useful. They are not required for the local assignment.

## Architecture Corrections

- Do not replace Java/Spring Boot with Python.
- Do not replace SQLite solely because the production lecture discusses distributed stores.
- Do not require a trie implementation.
- Do not claim a config property is an implemented cache/batch/trending feature.
- Do not treat the offline CSV loader's JDBC batching as the runtime batch-write enhancement.
- Document the SQL prefix range query as a local implementation detail, not as the exact production case-study design.

## Course-Aligned Local Architecture

Use Java/Spring Boot and SQLite for the local runnable assignment. Implement `GET /suggest` first using normalized prefix lookup and count-descending ranking. Then add cache-aside prefix-result caching across logical in-memory nodes routed by consistent hashing. Add `POST /search` and runtime batch aggregation to update total and recent counts. Use TTL, LRU, affected-prefix invalidation, and metrics to demonstrate the course concepts without adding unnecessary external infrastructure.
