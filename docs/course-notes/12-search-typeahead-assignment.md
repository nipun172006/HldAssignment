# 12 - Search Typeahead Assignment

## Source

- Page title: [SST-2028] HLD101 Assignment: Search Typeahead
- Source URL: <https://hld-notes.vercel.app/[SST-2028]%20HLD101%20Assignment_%20Search%20Typeahead.html>
- Date accessed: 2026-06-21

## Topics Taught

- Full assignment scope.
- Basic typeahead behavior.
- Search submission behavior.
- Dataset expectations.
- Cache and consistent hashing requirements.
- Trending ranking.
- Batch writes.
- UI expectations.
- Metrics and final submission requirements.

## Core Concepts

- Suggestions must match the typed prefix and return up to 10 results.
- Basic ranking is by search count.
- Search submissions should update counts and insert new queries.
- Cache stores suggestion results for prefixes.
- Consistent hashing chooses which cache node owns a prefix.
- Trending adds recent activity to all-time popularity.
- Batch writing reduces primary-store writes for repeated searches.
- The final project must be demonstrable through APIs, UI, metrics, docs, and viva explanations.

## Examples Used In Class

- `GET /suggest?q=<prefix>`.
- `POST /search`.
- `GET /cache/debug?prefix=<prefix>`.
- Dataset with query/count-like records.
- Performance evidence including latency, cache hits, and DB reads/writes.
- Rubric split across basic implementation, trending, and batching.

## Relevance To This Assignment

- Must implement: basic suggestion API, search API, cache, consistent hashing, debug endpoint, UI, metrics, and docs.
- Must implement for bonus: recency-aware ranking and runtime batch writes.
- Must explain: cache freshness, write-reduction trade-offs, failure before flush, and architecture decisions.
- Compatible implementation detail: Java, Spring Boot, React, SQLite, logical cache nodes.
- Useful production extension: real distributed cache/database infrastructure.
- Not relevant to this assignment: external managed services unless explicitly chosen and justified.

## Consequences For Our Java Project

- The current foundation is correct but incomplete.
- The next code phase should implement basic suggestions only.
- Cache, search writes, batching, trending, metrics, and UI should be sequenced after the basic API.
- The final README/report must include dataset source, setup, API docs, architecture, metrics, screenshots/video, and viva-ready explanations.
- Synthetic data should be treated as development data until final dataset-source requirements are settled.

## Viva Questions And Concise Answers

Q: What is the minimum basic API behavior?

A: `GET /suggest?q=<prefix>` returns up to 10 case-insensitive prefix matches sorted by count descending, handling empty and no-match inputs gracefully.

Q: What does `/cache/debug` prove?

A: It shows which logical cache node owns a prefix and whether that prefix is currently a cache hit or miss.

Q: What is the difference between trending and basic ranking?

A: Basic ranking uses all-time count only. Trending mixes all-time popularity with recent activity so newly popular searches can rise temporarily.

Q: What is the difference between loader batching and runtime batching?

A: Loader batching imports CSV efficiently offline. Runtime batching aggregates live search events before updating the primary store.
