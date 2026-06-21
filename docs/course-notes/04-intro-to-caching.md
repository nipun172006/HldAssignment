# 04 - Intro To Caching

## Source

- Page title: [SST-2028] Intro to Caching
- Source URL: <https://hld-notes.vercel.app/[SST-2028]%20Intro%20to%20Caching.html>
- Date accessed: 2026-06-21

## Topics Taught

- Why caches reduce latency.
- CDN and browser caching versus backend caching.
- Local cache versus global cache.
- Single global cache versus distributed global cache.
- Sharding and replication in cache systems.
- Load-balancer implications for local caches.

## Core Concepts

- A cache is a faster storage layer placed closer to the read path.
- Backend global cache is a separate shared layer, often represented by Redis-like systems.
- Local cache lives inside or beside one app server and can make routing stateful.
- Distributed cache can mean sharded data across nodes or replicated data across nodes.
- Consistent hashing is useful when different cache nodes own different keys.

## Examples Used In Class

- CDN edge caching for static/media content.
- Backend metadata lookups served from a cache.
- Redis or a Redis-like cluster as global backend cache.
- Local app-server caching and its load-balancer consequences.

## Relevance To This Assignment

- Must implement: a cache layer for prefix suggestions.
- Must explain: local logical in-memory nodes are an assignment demo of distributed cache behavior.
- Compatible implementation detail: using in-process Java cache nodes instead of real Redis.
- Useful production extension: replace logical nodes with Redis/Memcached cluster.
- Not relevant to this assignment: CDN-style static asset caching for typeahead results.

## Consequences For Our Java Project

- Cache entries should be keyed by normalized prefix.
- The project should not claim frontend/browser cache satisfies the backend cache requirement.
- The final design should explain local versus global cache terminology clearly.
- Cache routing should be separate from the SQLite repository.

## Viva Questions And Concise Answers

Q: What exactly is cached in this assignment?

A: The suggestion result for a normalized prefix, such as `iph -> [iphone, iphone 15, ...]`.

Q: Is the assignment cache a CDN?

A: No. It is backend application data caching for prefix suggestions.

Q: Why use logical cache nodes locally?

A: They demonstrate distributed cache routing and consistent hashing without requiring external infrastructure.
