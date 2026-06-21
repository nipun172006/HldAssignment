# Assignment Requirements

Sources:

- Assignment page: <https://hld-notes.vercel.app/[SST-2028]%20HLD101%20Assignment_%20Search%20Typeahead.html>
- Typeahead case study: <https://hld-notes.vercel.app/[SST-2028]%20Case%20Study_%20Google%20Search%20Typeahead.html>
- Typeahead continuation: <https://hld-notes.vercel.app/[SST-2028]%20Case%20Study_%20Typeahead%20-2.html>
- Current repository state inspected on 2026-06-21.

## Basic Typeahead Implementation

| Requirement | Meaning | Mandatory | Planned implementation location | Required test | Required demo evidence | Source page |
|---|---|---:|---|---|---|---|
| Minimum dataset size | Load at least 100,000 query-like records. | Yes | `data/`, `backend/src/main/java/com/hld/typeahead/dataset/` | Loader/generator tests plus DB verification | Row count output and source/load instructions | Assignment |
| Query and frequency data | Each suggestion candidate needs text plus count/frequency. | Yes | `queries.query`, `queries.normalized_query`, `queries.total_count` | Schema and loader tests | Sample DB verification and API response | Assignment |
| Suggestion API | Expose `GET /suggest?q=<prefix>`. | Yes | New controller/service/repository package | Controller and repository tests | Curl/browser demo | Assignment |
| Maximum 10 results | Return at most ten suggestions. | Yes | Suggest service/repository limit | Repository/controller tests | API response with <= 10 rows | Assignment |
| Prefix correctness | Every suggestion must start with the typed prefix after normalization. | Yes | Query normalizer plus indexed prefix query | Mixed prefix test cases | API demo with all matches valid | Assignment, Typeahead |
| Basic ranking | Sort by all-time count descending. | Yes | SQL order by `total_count DESC` with deterministic tie-break | Ranking tests | API response showing highest counts first | Assignment, Typeahead |
| Case-insensitive input | Mixed-case input should match normalized stored queries. | Yes | `QueryNormalizer` and repository | Tests for `IPH`, `iph`, whitespace | API demo | Assignment |
| Empty and invalid input | Empty/missing input must be handled gracefully. | Yes | Controller validation policy | Tests for no `q`, blank `q`, too-long input | API status/body demo | Assignment |
| No-match handling | Prefixes with no matches should return an empty result, not crash. | Yes | Suggest service/repository | Repository/controller no-match tests | API demo | Assignment |
| Search-submission API | Expose dummy search endpoint that records searched query. | Yes, later | New `POST /search` controller/service | Inserts, increments, validation | Curl/UI demo | Assignment |
| Existing-query count increment | Searching an existing normalized query increments count. | Yes, later | Search write path and batch flusher | DB update tests | Before/after count evidence | Assignment, Typeahead continuation |
| New-query insertion | Searching a new query creates a row. | Yes, later | Search write path and batch flusher | Insert tests | API and DB evidence | Assignment |
| Frontend debounce | User typing should avoid excessive API calls. | Yes, frontend | React search input/hook | UI tests where practical | Screen recording or manual demo | Assignment |
| Keyboard support | Dropdown should support keyboard navigation and submission. | Yes, frontend | React typeahead component | Component tests/manual QA | Screenshot/video | Assignment |
| Loading/error/no-result states | UI should show common request states. | Yes, frontend | React components | Component tests/manual QA | Screenshot/video | Assignment |
| Distributed logical cache | Cache layer must have multiple logical nodes. | Yes | Java in-memory cache node abstraction | Routing/cache tests | Debug endpoint/logs | Assignment, Caching |
| Consistent hashing | Prefix key owner must be chosen by consistent hashing. | Yes | Cache router using stable hash | Hash-ring tests | `/cache/debug` and logs | Assignment, Load balancing |
| Cache debug endpoint | Expose `GET /cache/debug?prefix=<prefix>`. | Yes | Cache controller/service | Controller tests | Curl demo showing node and hit/miss | Assignment |
| Expiration | Cache entries need TTL/freshness behavior. | Yes | Cache entry metadata | TTL expiry tests | Cache debug evidence | Assignment, Caching 2 |
| Eviction | Bounded cache should evict entries. | Yes | LRU per logical node | Capacity/eviction tests | Metrics/log evidence | Assignment, Caching 2 |
| Invalidation | Writes should invalidate affected prefixes or otherwise control freshness. | Yes | Search/batch flush after DB commit | Prefix invalidation tests | Before/after suggestion demo | Assignment, Typeahead continuation, Caching |
| Performance evidence | Report latency, cache hit rate, DB reads/writes. | Yes | Metrics service and scripts | Unit tests for metrics calculations | Performance report with average and p95 | Assignment |

## Trending Enhancement

| Requirement | Meaning | Mandatory | Planned implementation location | Required test | Required demo evidence | Source page |
|---|---|---:|---|---|---|---|
| Track recent activity | Store recent query events/counts by time window. | Yes for bonus | `recent_query_counts` and write path | Bucket aggregation tests | Recent bucket DB evidence | Assignment, Typeahead continuation |
| Historical and recent popularity | Ranking should use both all-time and recent counts. | Yes for bonus | Suggest ranking service | Ranking tests with controlled counts | Compare basic vs trending order | Assignment |
| Score design | Explain formula and weights. | Yes for bonus | Ranking service and docs | Formula tests | Report examples | Assignment |
| Expiration of temporary trends | Recent boosts should fade. | Yes for bonus | Time-window filter or decay policy | Window cutoff tests | Before/after window demo | Assignment, Typeahead continuation |
| Same suggestion flow | `GET /suggest` should incorporate enhanced rank, not a separate feature. | Yes for bonus | Suggest service | Integration tests | Same endpoint demo | Assignment |
| Cache freshness | Cache keys/invalidation must account for trending changes. | Yes for bonus | Cache key strategy/invalidation | Cache invalidation tests | Cache hit/miss and rank freshness evidence | Assignment |
| Demonstration evidence | Show the difference made by recency. | Yes for bonus | Script or UI scenario | Deterministic test data | Screenshots/API examples | Assignment |
| Trade-offs | Explain freshness, latency, and complexity. | Yes for docs | Final report | N/A | Written report | Assignment, CAP/PACELC |

## Batch-Write Enhancement

| Requirement | Meaning | Mandatory | Planned implementation location | Required test | Required demo evidence | Source page |
|---|---|---:|---|---|---|---|
| Runtime event buffer | Search events should enter an in-memory buffer/queue/log equivalent. | Yes for bonus | Search write service | Buffer tests | Metrics/log output | Assignment |
| Repeated-query aggregation | Multiple searches for the same query should combine before DB write. | Yes for bonus | Batch aggregator | Aggregation tests | Write reduction evidence | Assignment, Typeahead continuation |
| Size-based flush | Flush when buffered events reach a configured size. | Yes for bonus | Batch writer | Threshold tests | Logs/metrics | Assignment |
| Time-based flush | Flush periodically even if size threshold is not reached. | Yes for bonus | Scheduled batch writer | Timer tests where possible | Logs/metrics | Assignment |
| Database update reduction | Prove fewer DB writes than search events. | Yes for bonus | Metrics and batch writer | Metrics tests | Report with events vs DB writes | Assignment |
| Crash-before-flush trade-off | Discuss possible loss/staleness for buffered events. | Yes for docs | Final report | N/A | Written explanation | Assignment, Typeahead continuation |
| Failed-flush handling | Failed DB writes should be retried or retained when feasible. | Important | Batch writer | Failure tests | Logs/behavior explanation | Assignment |
| Graceful shutdown flush | Buffered updates should flush on app shutdown. | Important | Lifecycle hook | Unit/integration test where possible | Shutdown log/manual demo | Assignment |

Offline CSV loader batching is already implemented, but it is not the runtime batch-write enhancement. The assignment asks for batching search-count updates caused by `POST /search`.

## Documentation And Submission

| Requirement | Meaning | Mandatory | Planned implementation location | Required test | Required demo evidence | Source page |
|---|---|---:|---|---|---|---|
| Dataset source | Document the dataset source and loading process. | Yes | README/final docs | N/A | Source link and load command | Assignment |
| Setup instructions | Make backend/frontend/data setup reproducible. | Yes | README | Smoke run | Commands | Assignment |
| Architecture diagram | Explain API, DB, cache, batch writer, and metrics. | Yes | Docs | N/A | Mermaid/diagram | Assignment |
| API documentation | Document request/response/errors for all endpoints. | Yes | README/docs | Controller tests | Curl examples | Assignment |
| Performance report | Include latency, hit rate, DB reads/writes, p95. | Yes | Docs/scripts | Metrics tests | Report output | Assignment |
| Consistent-hashing demonstration | Show which node owns prefixes and how routing behaves. | Yes | `/cache/debug`, logs, docs | Hash tests | Debug endpoint examples | Assignment, Load balancing |
| Write-reduction demonstration | Show batched writes reduce DB updates. | Yes for bonus | Metrics/scripts | Batch tests | Report output | Assignment |
| Screenshots or video | Show UI and workflow. | Yes | Final submission assets | Manual QA | Screenshots/video | Assignment |
| Viva preparation | Be able to explain data model, cache, hashing, trending, batching, snippets. | Yes | Docs and code organization | N/A | This notes audit plus final docs | Assignment |
