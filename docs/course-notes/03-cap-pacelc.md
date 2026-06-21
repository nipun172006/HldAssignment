# 03 - CAP And PACELC

## Source

- Page title: [SST-2028] CAP-PACELC
- Source URL: <https://hld-notes.vercel.app/[SST-2028]%20CAP-PACELC.html>
- Date accessed: 2026-06-21

## Topics Taught

- Consistency definitions.
- Immediate consistency, eventual consistency, and data loss.
- Availability and partition tolerance.
- CAP theorem.
- PACELC trade-offs.
- Stateless application servers versus stateful storage systems.

## Core Concepts

- Consistency is about copies of data reflecting writes.
- Eventual consistency means a write will eventually appear in replicas/caches; it does not mean data stops changing forever.
- Stateless app servers are not themselves consistent or inconsistent because they do not own durable data.
- During partitions, systems trade consistency and availability.
- Even without partitions, PACELC asks whether the system favors latency or consistency.

## Examples Used In Class

- Contest leaderboard freshness.
- Booking/ticketing flows where availability and consistency trade off.
- IRCTC-style eventual allocation examples.
- Systems that deny requests to preserve consistency.

## Relevance To This Assignment

- Must implement: behavior that tolerates stale suggestions through cache TTL and batch writes.
- Must explain: suggestions are allowed to be eventually consistent.
- Compatible implementation detail: invalidating affected prefixes after successful writes to improve freshness.
- Useful production extension: multi-region consistency strategy.
- Not relevant to this assignment: implementing actual network partitions.

## Consequences For Our Java Project

- `GET /suggest` should prioritize low latency and accept controlled staleness after cache and batch features exist.
- `POST /search` count updates can be batched, with the crash-before-flush risk documented.
- The report should distinguish durable SQLite commits from stale cached suggestions.
- Metrics should help show the latency/freshness trade-off.

## Viva Questions And Concise Answers

Q: Is typeahead required to be immediately consistent?

A: No. The notes say stale reads are acceptable for typeahead because suggestions do not need strict transactional freshness.

Q: Where does eventual consistency appear in this project?

A: Cache TTL can serve stale suggestions, and batched search-count updates may delay when new counts affect rankings.

Q: What must still be reliable?

A: Once a batch flush commits to the database, the stored counts should be durable and internally consistent.
