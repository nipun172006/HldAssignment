# 02 - Load Balancing And Consistent Hashing

## Source

- Page title: [SST-2028] Load Balancing & Consistent Hashing
- Source URL: <https://hld-notes.vercel.app/[SST-2028]%20Load%20Balancing%20&%20Consistent%20Hashing.html>
- Date accessed: 2026-06-21

## Topics Taught

- Load balancing.
- Data sharding.
- Sharding keys.
- Routing algorithms.
- Round-robin routing versus key-based routing.
- Bucketing, mapping tables, and consistent hashing.

## Core Concepts

- Round robin works when every backend can answer every request.
- Sharded data needs deterministic key-based routing.
- A sharding key determines where a piece of data belongs.
- Mapping tables can work but become operationally expensive when nodes change.
- Consistent hashing maps both keys and servers onto a ring, reducing remapping when nodes are added or removed.

## Examples Used In Class

- Routing requests to application servers.
- Splitting data across multiple storage servers.
- Choosing a sharding key and retrieving the correct shard.
- Comparing simple routing with consistent hashing.

## Relevance To This Assignment

- Must implement: consistent hashing for cache-node ownership of prefix keys.
- Must explain: why round robin is not enough for sharded cache entries.
- Compatible implementation detail: SHA-256 or another stable hash.
- Useful production extension: adding/removing cache nodes with limited key movement.
- Not relevant to this assignment: real load balancer deployment.

## Consequences For Our Java Project

- The cache debug endpoint should show which logical cache node owns a prefix.
- Cache routing should be deterministic for the same prefix and node set.
- Tests should prove stable routing and reasonable behavior when nodes change.
- Consistent hashing should be applied to cache keys, not to the current SQLite database.

## Viva Questions And Concise Answers

Q: Why use consistent hashing for the cache?

A: The cache is sharded by prefix key. Consistent hashing lets the app find the owner node deterministically and limits remapping when logical nodes change.

Q: Why not round robin?

A: Round robin can send the same prefix to different nodes, causing misses or duplicated cache entries. Sharded cache data needs key-based routing.

Q: What is the sharding key here?

A: For the assignment cache, the sharding key is the normalized prefix.
