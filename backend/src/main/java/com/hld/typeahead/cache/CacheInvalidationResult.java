package com.hld.typeahead.cache;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

public record CacheInvalidationResult(
        int changedNormalizedQueryCount,
        int uniquePrefixCount,
        int uniqueCacheKeyCount,
        Set<String> cacheKeysWithEntriesRemoved,
        long physicalEntriesRemoved,
        long durationMilliseconds,
        boolean success,
        String failureMessage
) {

    public CacheInvalidationResult {
        if (changedNormalizedQueryCount < 0) {
            throw new IllegalArgumentException("Changed normalized-query count must not be negative.");
        }
        if (uniquePrefixCount < 0) {
            throw new IllegalArgumentException("Unique prefix count must not be negative.");
        }
        if (uniqueCacheKeyCount < 0) {
            throw new IllegalArgumentException("Unique cache-key count must not be negative.");
        }
        Objects.requireNonNull(cacheKeysWithEntriesRemoved, "cacheKeysWithEntriesRemoved");
        cacheKeysWithEntriesRemoved = Collections.unmodifiableSet(new LinkedHashSet<>(cacheKeysWithEntriesRemoved));
        if (physicalEntriesRemoved < 0) {
            throw new IllegalArgumentException("Physical entries removed must not be negative.");
        }
        if (durationMilliseconds < 0) {
            throw new IllegalArgumentException("Duration must not be negative.");
        }
        if (success && failureMessage != null) {
            throw new IllegalArgumentException("Successful invalidation must not include a failure message.");
        }
    }

    public int cacheKeysWithEntriesRemovedCount() {
        return cacheKeysWithEntriesRemoved.size();
    }
}
