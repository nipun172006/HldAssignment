package com.hld.typeahead.cache;

import java.time.Instant;

public record CacheInvalidationStats(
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

    public CacheInvalidationStats {
        if (successfulInvalidations < 0
                || failedInvalidations < 0
                || changedQueriesProcessed < 0
                || uniqueCacheKeysExamined < 0
                || cacheKeysWithEntriesRemoved < 0
                || physicalEntriesRemoved < 0) {
            throw new IllegalArgumentException("Invalidation counters must not be negative.");
        }
    }
}
