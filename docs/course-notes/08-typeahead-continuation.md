# 08 - Typeahead Continuation

## Source

- Page title: [SST-2028] Case Study: Typeahead -2
- Source URL: <https://hld-notes.vercel.app/[SST-2028]%20Case%20Study_%20Typeahead%20-2.html>
- Date accessed: 2026-06-21

## Topics Taught

- Trie-based typeahead.
- Top-k data augmentation.
- Reframing trie nodes as prefix keys.
- Search Frequency DB and Top Suggestions DB.
- Key-value stores for fast prefix lookup.
- Updating affected prefixes.
- Batching and sampling.
- Recency and decay.
- Geo/personalized extensions.

## Core Concepts

- A plain trie can find the prefix node, but searching the whole subtree for top suggestions is too expensive at large scale.
- Storing top suggestions at every trie node makes reads fast but makes writes heavier.
- In HLD terms, that optimization becomes a prefix-to-top-k storage problem.
- A search count update only affects prefixes of the searched query.
- Updating every prefix on every search is write-heavy.
- Batching reduces write pressure while keeping suggestions eventually consistent.
- Sampling reduces writes further but can lose exact count fidelity.
- Recency can be handled with recent windows or count decay so temporary trends fade.

## Examples Used In Class

- Trie node fields for children, terminal flag, and count.
- Storing top suggestions per prefix.
- Redis/Memcached/DynamoDB-like lookup stores.
- Updating prefixes of a query such as all prefixes of a completed search string.
- Batching updates after enough count movement.
- Decaying historical counts or merging recent and all-time candidates.

## Relevance To This Assignment

- Must implement: prefix suggestions and search-count updates.
- Must implement: batch writes for the bonus requirement.
- Must implement: recency-aware ranking for the trending bonus.
- Must explain: trie is a conceptual route, not required local storage.
- Compatible implementation detail: SQL range query locally instead of precomputed prefix DB.
- Useful production extension: sampling, geo-specific suggestions, personalization, and typo handling.

## Consequences For Our Java Project

- Do not implement a trie just because the lecture introduces one.
- Local `queries` table can act as Search Frequency DB.
- Cache entries can act as Top Suggestions DB for the assignment.
- Invalidation should target prefixes of the normalized searched query.
- Runtime batch writer must be separate from offline CSV loader batching.
- `recent_query_counts` hourly buckets are compatible with the recency-window idea.

## Viva Questions And Concise Answers

Q: Why not use a plain trie?

A: A plain trie still needs to search a potentially huge subtree to find top results. The optimized form stores top suggestions per prefix.

Q: Which prefixes are affected when a query count changes?

A: Only prefixes of that normalized query.

Q: Does batching lose data?

A: Batching by itself delays updates. Data loss risk comes from volatile buffered events if the app crashes before flushing.
