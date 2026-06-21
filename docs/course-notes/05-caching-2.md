# 05 - Caching 2

## Source

- Page title: [SST-2028] - Caching 2
- Source URL: <https://hld-notes.vercel.app/[SST-2028]%20-%20Caching%202.html>
- Date accessed: 2026-06-21

## Topics Taught

- Cache-aside read flow.
- Time to Live.
- Lazy invalidation.
- Write-around, write-through, and write-back.
- Eviction policies.
- LRU as the usual default.

## Core Concepts

- In cache-aside, the application checks cache first, reads from the database on miss, returns the result, and then stores it in cache.
- TTL invalidates entries after a fixed lifetime and provides eventual consistency.
- Lower TTL improves freshness but creates more misses; higher TTL improves hit rate but increases staleness.
- Write-through is fresher but harder/slower when distributed systems need atomicity.
- Write-back is fast but risks data loss if cache fails before flushing.
- Eviction is needed when cache capacity is bounded; LRU is a strong default.

## Examples Used In Class

- Expiring entries at a configured time.
- User-preference caching where eventual consistency is acceptable.
- Comparing TTL with write-around recomputation.
- Evicting least recently used entries when cache fills.

## Relevance To This Assignment

- Must implement: cache-aside prefix suggestion caching.
- Must implement: TTL expiration.
- Must implement: bounded LRU eviction.
- Must explain: TTL and batched writes create eventual consistency.
- Compatible implementation detail: per-node cache capacity.
- Not relevant to this assignment: distributed two-phase commit for write-through cache/database consistency.

## Consequences For Our Java Project

- Use cache-aside around the suggestion repository.
- Store expiry time with every cached prefix result.
- Enforce node capacity with LRU ordering.
- Add tests for cache hit, miss, expiry, and eviction.
- Avoid write-back cache as the durable count-update mechanism.

## Viva Questions And Concise Answers

Q: Why TTL?

A: TTL gives a simple freshness bound and demonstrates eventual consistency, which is acceptable for typeahead suggestions.

Q: Why LRU?

A: It keeps recently requested prefixes and evicts cold prefixes when capacity is reached.

Q: Is cache-aside the same as write-through?

A: No. In cache-aside, the application owns lookup and population logic. Write-through writes cache and database together.
