# Current Code Audit

Inspected on 2026-06-21. This audit records what exists now and classifies each part against the course notes.

## Java And Spring Boot

Status: Keep unchanged.

- Current implementation uses Java 23, Spring Boot 3.5.15, Maven, `spring-boot-starter-web`, validation, SQLite JDBC, Commons CSV, and tests.
- The notes do not require Python. Python appears in classroom examples and pseudocode only.
- Java remains a valid implementation choice because the assignment evaluates system design behavior, API correctness, caching, hashing, batching, metrics, and explainability, not a specific language.
- Spring Boot is compatible with the assignment's API expectations and local runnable requirement.

Classification: Keep unchanged.

## SQLite And Direct JDBC

Status: Keep but explain better.

- Current storage uses SQLite through direct JDBC, one connection per operation, prepared statements, explicit transactions, WAL mode, `busy_timeout`, `foreign_keys`, and `synchronous=NORMAL`.
- The SQL vs NoSQL note says relational databases are the default until there is a justified need for NoSQL. It also explains that SQL can work well at low/local scale, while distributed production scale often pushes toward specialized stores.
- The typeahead case study discusses a search-frequency database and a prefix/top-suggestions database, with Redis/Memcached/DynamoDB-like systems as examples for production lookup.
- SQLite is acceptable for this local assignment because it satisfies query-count persistence, deterministic tests, and 100,000+ local records.
- The final report should explicitly say SQLite is the local primary data store, while production scale would use sharded/distributed storage and probably a precomputed prefix-to-suggestions store or cache.

Classification: Keep but explain better.

## Schema

Status: Keep unchanged.

Current table:

```text
queries(
  id,
  query,
  normalized_query,
  total_count,
  created_at,
  updated_at
)
```

Audit:

- `normalized_query` is unique, which matches the need to aggregate counts for the same query after normalization.
- `total_count` directly supports all-time popularity ranking.
- `idx_queries_normalized_query` supports indexed prefix lookup in the local implementation.
- UTC-style text timestamps support explainability and future update timing.
- This table is a good local equivalent of the course's search-frequency store.

Current table:

```text
recent_query_counts(
  normalized_query,
  bucket_start,
  count
)
```

Audit:

- `(normalized_query, bucket_start)` supports one count per query per time bucket.
- Indexes on normalized query and bucket start support future recent-count aggregation.
- Hourly UTC buckets are not explicitly required by the notes, but they are compatible with the course's daily/weekly/recent-window discussion.
- This table should remain unused until trending/search write paths are implemented.

Classification: Keep unchanged.

## Query Normalization

Status: Keep unchanged.

Current behavior:

- Rejects null.
- Cleans repeated/leading/trailing whitespace.
- Rejects empty cleaned query.
- Enforces max query length by Unicode code point count.
- Produces a display query and `Locale.ROOT` lower-case normalized query.
- Preserves punctuation and Unicode characters instead of over-stripping user input.

Audit:

- Case-insensitive matching is required by the assignment and this implementation supports it.
- Whitespace cleanup makes duplicate aggregation stable.
- Punctuation preservation is acceptable because the assignment does not require stemming, tokenization, typo correction, or punctuation removal.
- Unicode behavior is reasonable for a local assignment. The final docs should explain that normalization is intentionally conservative.

Classification: Keep unchanged.

## Dataset Generator

Status: Keep but explain better.

- The deterministic demo generator creates 120,000 unique normalized rows and includes query-like phrases across products, locations, education, and technology.
- It proves the data pipeline and local performance with more than 100,000 queries.
- It is synthetic development data, not an open-source dataset source.
- The assignment page allows open-source query/keyword/product/page-title datasets and counts or derived counts. Before final submission, the project still needs a real source or a clearly accepted assignment-specific dataset explanation.

Classification: Keep but explain better.

## Dataset Loader

Status: Keep unchanged.

- Accepts UTF-8 CSV with `query,count`.
- Aggregates duplicate normalized queries before persistence.
- Supports replace and add loading modes.
- Uses prepared statements, JDBC batches, explicit transactions, and rollback on failure.
- Skips invalid rows with bounded reporting.
- Uses the same normalizer as the runtime code.

Audit:

- This is aligned with the dataset phase.
- Loader batching is offline ingestion batching. It does not satisfy the later runtime batch-write enhancement for search events.

Classification: Keep unchanged.

## Existing Tests

Status: Keep unchanged.

Implemented test areas:

- Database connection factory.
- Schema initializer.
- Database verifier.
- Dataset generator.
- Dataset loader.
- Health endpoint.
- Query normalizer.
- Frontend backend-status smoke behavior.

Audit:

- These tests are useful foundation coverage.
- They do not claim suggestion/search/cache/batch/trending behavior is implemented.
- Future tests should be added at the repository/service/controller layer for each new feature.

Classification: Keep unchanged.

## Component Classification Summary

| Component | Classification | Reason |
|---|---|---|
| Java 23 + Spring Boot + Maven | Keep unchanged | No note requires another backend language. |
| React + Vite | Keep unchanged | Compatible with UI requirement. |
| SQLite + direct JDBC | Keep but explain better | Correct local implementation; production-scale explanation needed. |
| WAL mode and transactions | Keep unchanged | Aligns with durability concepts from database internals notes. |
| `queries` schema | Keep unchanged | Stores normalized query and all-time count. |
| `recent_query_counts` schema | Keep unchanged | Compatible with future recent ranking. |
| Prefix index | Keep unchanged | Supports local prefix query. |
| Query normalization | Keep unchanged | Satisfies case/whitespace behavior. |
| Synthetic dataset generator | Keep but explain better | Good development data, not final open-source source. |
| CSV loader | Keep unchanged | Correct ingestion pipeline. |
| Existing tests | Keep unchanged | Good baseline coverage. |
| Config placeholders for cache/batch/trending/metrics | Not answered by notes as implemented features | Useful future config, but not implementation. |

## No Current Replacements Required

No implemented component genuinely conflicts with the notes or assignment. The main correction is documentation and framing: local SQLite/range lookup is an assignment implementation, while production typeahead would use a distributed/precomputed prefix-suggestion design.
