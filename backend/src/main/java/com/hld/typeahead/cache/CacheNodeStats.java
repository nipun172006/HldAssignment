package com.hld.typeahead.cache;

import java.util.Objects;

public record CacheNodeStats(
        String nodeName,
        int capacity,
        int keyCount,
        long hits,
        long misses,
        long evictions,
        long expirations,
        long sets,
        long deletes,
        long errors,
        boolean connected
) {

    public CacheNodeStats {
        Objects.requireNonNull(nodeName, "nodeName");
        if (nodeName.isBlank()) {
            throw new IllegalArgumentException("Cache node name must not be blank.");
        }
        if (capacity <= 0) {
            throw new IllegalArgumentException("Cache node capacity must be positive.");
        }
        if (keyCount < 0 || keyCount > capacity) {
            throw new IllegalArgumentException("Cache key count must be between zero and capacity.");
        }
        if (hits < 0 || misses < 0 || evictions < 0 || expirations < 0
                || sets < 0 || deletes < 0 || errors < 0) {
            throw new IllegalArgumentException("Cache counters must be non-negative.");
        }
    }
}
