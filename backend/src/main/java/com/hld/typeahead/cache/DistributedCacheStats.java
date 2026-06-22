package com.hld.typeahead.cache;

import java.util.List;
import java.util.Objects;

public record DistributedCacheStats(
        int physicalNodeCount,
        int ringPositionCount,
        int totalKeyCount,
        long totalHits,
        long totalMisses,
        long totalEvictions,
        long totalExpirations,
        long totalSets,
        long totalDeletes,
        long totalErrors,
        List<CacheNodeStats> nodeStats
) {

    public DistributedCacheStats {
        Objects.requireNonNull(nodeStats, "nodeStats");
        if (physicalNodeCount < 0 || ringPositionCount < 0 || totalKeyCount < 0) {
            throw new IllegalArgumentException("Distributed cache sizes must be non-negative.");
        }
        if (totalHits < 0 || totalMisses < 0 || totalEvictions < 0
                || totalExpirations < 0 || totalSets < 0 || totalDeletes < 0 || totalErrors < 0) {
            throw new IllegalArgumentException("Distributed cache counters must be non-negative.");
        }
        nodeStats = List.copyOf(nodeStats);
    }
}
