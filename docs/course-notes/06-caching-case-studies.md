# 06 - Caching Case Studies

## Source

- Page title: [SST-2028] Caching Case Studies
- Source URL: <https://hld-notes.vercel.app/[SST-2028]%20Caching%20Case%20Studies.html>
- Date accessed: 2026-06-21

## Topics Taught

- A repeatable cache design process.
- Choosing whether caching is needed.
- Local versus global cache.
- Single versus distributed cache.
- Cache invalidation and eviction.
- Load-balancer impact.
- Code judge and leaderboard examples.

## Core Concepts

- Cache design should be justified by the read path and latency needs.
- Cache placement depends on whether data should be shared across app servers.
- Distributed cache is useful when data is too large or too hot for one node.
- Invalidation strategy should be chosen explicitly.
- Eviction strategy should be chosen explicitly when capacity is bounded.
- The cache should store the final expensive/read-heavy object when that improves latency.

## Examples Used In Class

- Code judge testcase files cached on app servers.
- Contest leaderboard cached as ranklist/page data.
- Redis-like global cache for shared leaderboard results.
- TTL/write-around trade-offs for changing data.

## Relevance To This Assignment

- Must implement: cache design with routing, invalidation, eviction, and explanation.
- Must explain: why suggestions are cacheable.
- Compatible implementation detail: cache stores full suggestion lists per prefix.
- Useful production extension: Redis/Memcached as real global cache.
- Not relevant to this assignment: caching large testcase files or full ranklists.

## Consequences For Our Java Project

- Follow the course's cache-design checklist in final docs.
- Store prefix suggestion responses, not raw DB rows for unrelated queries.
- Expose debug/metrics so cache behavior is visible.
- Keep cache business logic in Java services, not hidden inside a database.

## Viva Questions And Concise Answers

Q: Why is caching useful for typeahead?

A: Popular prefixes are requested repeatedly, and cached prefix results avoid repeated database reads.

Q: Is the cache single or distributed?

A: For the assignment, it should be multiple logical nodes using consistent hashing. In production, that maps to a distributed global cache.

Q: What invalidates cached suggestions?

A: TTL can expire them, and count updates can invalidate prefixes affected by the searched query.
