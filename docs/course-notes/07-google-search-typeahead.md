# 07 - Google Search Typeahead

## Source

- Page title: [SST-2028] Case Study: Google Search Typeahead
- Source URL: <https://hld-notes.vercel.app/[SST-2028]%20Case%20Study_%20Google%20Search%20Typeahead.html>
- Date accessed: 2026-06-21

## Topics Taught

- Typeahead problem definition.
- Typeahead versus autocomplete terminology.
- Functional and non-functional requirements.
- API shape for suggestions and search logging.
- Popularity-based ranking.
- Prefix matching.
- Scale and read/write estimation.
- Accepting stale reads.

## Core Concepts

- Typeahead suggestions are globally popular past searches matching the typed prefix.
- The core user-facing API maps a partial query to a suggestion list.
- The internal write path logs completed searches so future suggestions can change.
- Ranking starts with search count/frequency.
- Relevance means the returned suggestion starts with the user's prefix.
- Typeahead is read-heavy and latency-sensitive.
- Some staleness is acceptable because a suggestion list does not need transactional correctness.

## Examples Used In Class

- Google-style search suggestions.
- `typeahead(partial_query)` returning a bounded suggestion list.
- `log_search(search_query)` recording a completed query.
- Estimating very high request volume and unique query growth.
- Starting suggestions only after enough characters in a production-style product decision.

## Relevance To This Assignment

- Must implement: `GET /suggest`, prefix matching, count-based top results, and `POST /search`.
- Must explain: stale reads are acceptable.
- Compatible implementation detail: assignment returns top 10 instead of the lecture's smaller example limit.
- Useful production extension: minimum prefix length to reduce load.
- Not relevant to this assignment: exact Google-scale traffic numbers.

## Consequences For Our Java Project

- The existing `queries.total_count` is the right foundation for basic ranking.
- The next phase should implement `GET /suggest` before cache/trending/batching.
- Do not require immediate consistency after every search.
- The assignment page asks graceful handling of empty input, so a production min-length rule should not override required API behavior unless documented carefully.

## Viva Questions And Concise Answers

Q: What is the basic ranking signal?

A: All-time search frequency, stored as `total_count`.

Q: Why can typeahead be stale?

A: A slightly old suggestion list is usually acceptable because it does not represent critical transactional state.

Q: What are the two main APIs conceptually?

A: A read API for suggestions and a write/logging API for completed searches.
