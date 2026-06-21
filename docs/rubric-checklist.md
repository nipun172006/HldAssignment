# Rubric Checklist

| Requirement | Status | Evidence |
|---|---|---|
| Java/Spring Boot backend | Complete | `backend/pom.xml`, Spring controllers and services |
| React frontend | Complete | `frontend/src/App.jsx` |
| SQLite through direct JDBC | Complete | `DatabaseConnectionFactory`, repository classes |
| 100,000+ query dataset | Complete | Local 120,000-row development database |
| Health endpoint | Complete | `GET /health` |
| Suggestions endpoint | Complete | `GET /suggest` |
| Overall ranking | Complete | `ranking=overall` |
| Trending ranking | Complete | `ranking=trending` |
| Global trending endpoint | Complete | `GET /trending?limit=10` |
| Search submission | Complete | `POST /search` |
| Runtime batch writes | Complete | `SearchEventBuffer`, `BatchWriter` |
| Recent hourly counts | Complete | `recent_query_counts` updates during flush |
| Cache-aside | Complete | `SuggestionService`, `GlobalTrendingService` |
| Multiple logical cache nodes | Complete | `DistributedSuggestionCache` |
| Consistent hashing | Complete | `ConsistentHashRing` |
| TTL and LRU | Complete | `CacheNode` |
| Targeted invalidation | Complete | `SuggestionCacheInvalidationListener` |
| Metrics endpoint | Complete | `GET /metrics` |
| Frontend debounce and keyboard support | Complete | `frontend/src/App.jsx`, `frontend/src/App.test.jsx` |
| Demo scripts | Complete | `scripts/` |
| Tests | Complete | Backend and frontend test suites |
| Documentation | Complete | Root README and `docs/` files |

## Out Of Scope By Design

- Redis, Kafka, ORM, and cloud services
- Machine-learning ranking
- Multi-process cache invalidation
- Durable queue for crash recovery
