# Search Typeahead System

Java/Spring Boot and React implementation of the HLD course Search Typeahead assignment.

The project uses direct JDBC over SQLite, in-memory runtime batching, three standalone Redis cache nodes, SHA-256 consistent hashing with virtual nodes, TTL/LRU, cache-aside reads, targeted invalidation, and a React typeahead UI. It does not use Python, Kafka, cloud services, an ORM, Redux, Tailwind, Axios, or a heavy UI library.

## Features

- `GET /health`
- `GET /suggest?q=<prefix>&ranking=overall`
- `GET /suggest?q=<prefix>&ranking=trending`
- `POST /search`
- `GET /trending?limit=10`
- `GET /metrics`
- Development endpoints: `POST /admin/batch/flush`, `GET /admin/batch/status`, `GET /admin/cache/invalidation/status`, `GET /cache/debug`
- 120,000-row local development database under `data/`
- Runtime event aggregation and batch writes into `queries` and `recent_query_counts`
- Historical ranking by `total_count`
- Trending ranking by historical count plus recent hourly activity
- Three independent Redis cache nodes with consistent hashing, virtual nodes, TTL, and LRU eviction
- Cache-aside suggestion and global trending reads
- Post-commit targeted invalidation for overall prefix keys, trending prefix keys, and the global trending key
- React/Vite search UI with debounce, stale request cancellation, keyboard navigation, mouse selection, ranking toggle, global trending, loading/error/no-results states, and responsive CSS

## Prerequisites

- Java 23
- Maven 3.9+
- Node.js and npm

This machine uses:

```bash
export JAVA_HOME=/Library/Java/JavaVirtualMachines/jdk-23.jdk/Contents/Home
export PATH="$JAVA_HOME/bin:$PATH"
```

## Project Structure

```text
backend/   Spring Boot API, direct JDBC repositories, cache, batching, metrics
docker-compose.yml Redis instances configuration
frontend/  React + Vite UI and component tests
data/      Local SQLite development database
scripts/   Assignment demonstration scripts
```

## Dataset Generation

The assignment requires a dataset of search queries. We provide two CLI tools to generate a 120,000-row mock dataset and load it into the local SQLite database.

From the `backend` directory, run the dataset generator to create the CSV file:

```bash
cd backend
JAVA_HOME=/Library/Java/JavaVirtualMachines/jdk-23.jdk/Contents/Home mvn compile exec:java \
  -Dexec.mainClass="com.hld.typeahead.dataset.DemoDatasetGeneratorCli" \
  -Dexec.args="--output ../data/dataset.csv --rows 120000"
```

Next, load the generated dataset into the SQLite database:

```bash
JAVA_HOME=/Library/Java/JavaVirtualMachines/jdk-23.jdk/Contents/Home mvn compile exec:java \
  -Dexec.mainClass="com.hld.typeahead.dataset.DatasetLoaderCli" \
  -Dexec.args="--csv ../data/dataset.csv --db ../data/search_typeahead.db"
```

This will create `data/search_typeahead.db` and initialize all required tables.

## Run Backend

First, ensure the Docker daemon is running, then start the three Redis cache nodes:

```bash
docker compose down --remove-orphans
docker compose up -d
docker compose ps
```

The three standalone Redis nodes will listen on ports `6379`, `6380`, and `6381`.

Then, start the application:

```bash
cd backend
JAVA_HOME=/Library/Java/JavaVirtualMachines/jdk-23.jdk/Contents/Home mvn spring-boot:run
```

The backend listens on `http://127.0.0.1:8000` by default.

Useful environment variables:

```text
DATABASE_PATH=../data/search_typeahead.db
CACHE_TTL_SECONDS=60
CACHE_NODE_CAPACITY=1000
CACHE_VIRTUAL_NODES=100
CACHE_BACKEND=redis
REDIS_NODE_1_URI=redis://localhost:6379
REDIS_NODE_2_URI=redis://localhost:6380
REDIS_NODE_3_URI=redis://localhost:6381
BATCH_ENABLED=true
BATCH_FLUSH_INTERVAL_SECONDS=5
BATCH_SIZE=100
TRENDING_WINDOW_HOURS=24
TRENDING_RECENCY_WEIGHT=2.0
TRENDING_CANDIDATE_LIMIT=100
LATENCY_SAMPLE_LIMIT=1000
```

## Run Frontend

```bash
cd frontend
npm install
npm run dev
```

The frontend dev server listens on `http://localhost:5173` by default.

## Test And Build

Backend:

```bash
cd backend
JAVA_HOME=/Library/Java/JavaVirtualMachines/jdk-23.jdk/Contents/Home mvn test
JAVA_HOME=/Library/Java/JavaVirtualMachines/jdk-23.jdk/Contents/Home mvn clean package
```

Frontend:

```bash
cd frontend
npm test
npm run build
```

## API Examples

Overall suggestions:

```bash
curl "http://127.0.0.1:8000/suggest?q=iph&ranking=overall"
```

Trending suggestions:

```bash
curl "http://127.0.0.1:8000/suggest?q=iph&ranking=trending"
```

Submit a search event:

```bash
curl -X POST "http://127.0.0.1:8000/search" \
  -H "Content-Type: application/json" \
  -d '{"query":"iphone 15"}'
```

Flush the in-memory batch for deterministic local demos:

```bash
curl -X POST "http://127.0.0.1:8000/admin/batch/flush"
```

Global trending:

```bash
curl "http://127.0.0.1:8000/trending?limit=10"
```

Metrics:

```bash
curl "http://127.0.0.1:8000/metrics"
```

Cache debug:

```bash
curl "http://127.0.0.1:8000/cache/debug?prefix=iph&ranking=trending"
```

## Ranking

Overall ranking keeps the assignment baseline behavior:

```text
ORDER BY total_count DESC, normalized_query ASC
```

Trending ranking combines historical and recent activity:

```text
score = log1p(total_count) + recencyWeight * log1p(recent_count)
```

Recent activity comes from `recent_query_counts` hourly UTC buckets inside the configured rolling window, default 24 hours. The backend queries both historical candidates and recent candidates, combines and deduplicates them, then sorts by score descending and normalized query ascending for deterministic ties.

## Cache And Invalidation

Suggestion reads use cache-aside:

1. Normalize the prefix.
2. Build `suggest:overall:<prefix>` or `suggest:trending:<prefix>`.
3. Route the key through the SHA-256 consistent hash ring.
4. Read the responsible Redis cache node via Lettuce.
5. On miss, read SQLite and set the cache entry.

If a connection to a Redis node fails or encounters a timeout, the application treats it as a cache miss and falls back to reading from the SQLite database directly, returning `"source": "database"`. This graceful failure behavior ensures the API remains fully available even if a Redis container goes down.

Global trending uses the cache key `suggest:trending:global`.

After a successful batch commit, targeted invalidation removes all affected overall and trending prefix keys plus the global trending key. It runs post-commit, so failed database writes do not evict valid cache entries. TTL remains the fallback if invalidation cannot run.

## Batch Writes

`POST /search` accepts a normalized search event into an in-memory aggregated buffer and returns immediately:

```json
{
  "message": "Searched"
}
```

The batch writer flushes by time, by size, manually, and during graceful shutdown. A successful flush writes one SQLite transaction that updates `queries.total_count` and the current UTC hour bucket in `recent_query_counts`. Repeated query events are combined before the write, which demonstrates write reduction.

The metrics endpoint reports logical application updates, not low-level SQLite page writes.

## Demo Scripts

Run from the project root:

```bash
scripts/redis-start.sh
scripts/redis-status.sh
scripts/ranking-demo.sh
scripts/consistent-hashing-demo.sh
```

The next two scripts expect a running backend:

```bash
scripts/cache-benchmark.sh
scripts/batch-write-demo.sh
```

Optional variables:

```bash
BASE_URL=http://127.0.0.1:8000 PREFIX=iph RANKING=trending REQUESTS=25 scripts/cache-benchmark.sh
BASE_URL=http://127.0.0.1:8000 QUERY="batch demo query" EVENTS=20 scripts/batch-write-demo.sh
```

Stop only this project’s Redis containers:

```bash
scripts/redis-stop.sh
```

## Project Report

The formal architecture, API, design-tradeoff, dataset, and performance report is submitted separately as a PDF. Report source files are intentionally excluded from this source-code repository.

## Limitations

- Invalidation is single-process. A multi-instance production deployment would need a shared cache or invalidation channel.
- Runtime search events accepted but not yet flushed can be lost on a hard process crash.
- The dataset is a deterministic local development dataset for assignment demonstration.
- The implementation focuses on the taught HLD building blocks, not machine-learning ranking or cloud deployment.
