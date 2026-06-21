# 11 - NoSQL Internals: Bloom Filter And Sparse Index

## Source

- Page title: [SST-2028] NoSQL Internals - LSM Tree + Bloom Filter + Sparse Index
- Source URL: <https://hld-notes.vercel.app/[SST-2028]%20NoSQL%20Internals%20-%20LSM%20Tree%20%2B%20Bloom%20Filter%20%2B%20Sparse%20Index.html>
- Date accessed: 2026-06-21

## Topics Taught

- Large SSTable lookup costs.
- Dense versus sparse indexes.
- Bloom filters.
- Tombstones.
- MemTable/WAL relationship.
- Read optimization for LSM-style storage.

## Core Concepts

- A full dense index over huge sorted files can be too large.
- Sparse indexes store only selected keys and rely on sorted data to narrow the search.
- Bloom filters help skip files that definitely do not contain a key.
- Bloom filters can have false positives but not false negatives.
- Tombstones represent deletes until compaction can safely remove old values.

## Examples Used In Class

- Estimating index size for very large SSTables.
- Reducing index memory with sparse entries.
- Using Bloom filters before searching disk files.
- Tombstone handling during compaction.

## Relevance To This Assignment

- Must explain: optional production storage internals only if needed.
- Compatible implementation detail: using normal database indexes locally.
- Useful production extension: Bloom filters and sparse indexes inside a storage engine.
- Not relevant to this assignment: implementing Bloom filters for suggestion search.

## Consequences For Our Java Project

- Do not add Bloom filters to the assignment app.
- Use SQLite indexes for local prefix lookup.
- Mention Bloom filters only as internals of possible production NoSQL storage, not as application code.
- Keep the implementation focused on APIs, cache, hashing, batching, trending, and metrics.

## Viva Questions And Concise Answers

Q: Should this project implement a Bloom filter?

A: No. Bloom filters are storage-engine internals in this context, not required application behavior.

Q: What does a sparse index optimize?

A: It reduces memory/index size while still using sorted data to narrow disk reads.

Q: How is this connected to the assignment?

A: It helps explain production storage trade-offs, but the local app should rely on SQLite indexes.
