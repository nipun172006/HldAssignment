package com.hld.typeahead.api;

import com.hld.typeahead.cache.CacheInvalidationStats;
import java.time.Instant;

public record CacheInvalidationStatusResponse(
        long successfulInvalidations,
        long failedInvalidations,
        long changedQueriesProcessed,
        long uniqueCacheKeysExamined,
        long cacheKeysWithEntriesRemoved,
        long physicalEntriesRemoved,
        Instant lastSuccessfulInvalidationTime,
        Instant lastFailedInvalidationTime,
        String lastError
) {

    public static CacheInvalidationStatusResponse from(CacheInvalidationStats stats) {
        return new CacheInvalidationStatusResponse(
                stats.successfulInvalidations(),
                stats.failedInvalidations(),
                stats.changedQueriesProcessed(),
                stats.uniqueCacheKeysExamined(),
                stats.cacheKeysWithEntriesRemoved(),
                stats.physicalEntriesRemoved(),
                stats.lastSuccessfulInvalidationTime(),
                stats.lastFailedInvalidationTime(),
                stats.lastError()
        );
    }
}
