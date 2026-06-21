package com.hld.typeahead.search;

import java.time.Instant;
import java.util.Objects;
import java.util.Set;

public record BatchPersistenceResult(
        long totalEventsPersisted,
        long uniqueQueryUpdatesPersisted,
        Set<String> changedNormalizedQueries,
        Instant bucketStart,
        long elapsedMilliseconds
) {

    public BatchPersistenceResult {
        Objects.requireNonNull(changedNormalizedQueries, "changedNormalizedQueries");
        Objects.requireNonNull(bucketStart, "bucketStart");
        changedNormalizedQueries = Set.copyOf(changedNormalizedQueries);
    }
}
