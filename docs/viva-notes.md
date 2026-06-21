# Viva Notes

## What Problem Does The System Solve?

It returns search suggestions while the user types. Suggestions are ranked by historical popularity or by trending popularity using recent search activity.

## Why Normalize Queries?

Normalization makes `IPHONE`, `iphone`, and repeated whitespace map to the same stored query. This keeps ranking and caching deterministic.

## How Does Overall Ranking Work?

Overall ranking sorts matching prefixes by `total_count DESC`, then `normalized_query ASC` for stable tie-breaking.

## How Does Trending Ranking Work?

The system uses recent hourly buckets from `recent_query_counts` and the formula:

```text
log1p(total_count) + recencyWeight * log1p(recent_count)
```

It queries both historical and recent candidates so a newly active query is not hidden just because it was not historically popular.

## Why Use Cache-Aside?

Cache-aside is simple and taught in the caching notes. The service reads cache first, reads SQLite on miss, then stores the result. TTL handles eventual cleanup and targeted invalidation handles freshness after writes.

## Why Consistent Hashing?

Consistent hashing routes keys to logical cache nodes and avoids remapping most keys when the node count changes. Virtual nodes improve distribution.

## How Are Writes Reduced?

`POST /search` events are aggregated in memory by normalized query. If 20 users search the same query before flush, the database receives one logical update instead of 20.

## What Happens On Failed Flush?

The failed snapshot is merged back into the active buffer, and cache invalidation does not run. This preserves accepted events in memory and avoids evicting valid cache entries.

## What Is Eventually Consistent?

Before a batch flush commits, suggestions and global trending can show previous counts. After commit, affected cache keys are invalidated and the next read refreshes from SQLite.

## What Are The Main Limitations?

The cache is in-process, invalidation is single-process, and a hard crash can lose unflushed events. These are acceptable for the local course assignment and are documented as production extensions.
