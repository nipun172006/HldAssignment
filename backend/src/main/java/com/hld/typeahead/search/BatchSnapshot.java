package com.hld.typeahead.search;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

public record BatchSnapshot(
        Map<String, PendingSearchUpdate> updatesByNormalizedQuery,
        long totalEventCount
) {

    public BatchSnapshot {
        Objects.requireNonNull(updatesByNormalizedQuery, "updatesByNormalizedQuery");
        if (totalEventCount < 0) {
            throw new IllegalArgumentException("Total event count must be non-negative.");
        }

        LinkedHashMap<String, PendingSearchUpdate> copiedUpdates = new LinkedHashMap<>();
        long countedEvents = 0;
        for (Map.Entry<String, PendingSearchUpdate> entry : updatesByNormalizedQuery.entrySet()) {
            PendingSearchUpdate update = Objects.requireNonNull(entry.getValue(), "update");
            if (!update.normalizedQuery().equals(entry.getKey())) {
                throw new IllegalArgumentException("Snapshot key must match normalized query.");
            }
            copiedUpdates.put(entry.getKey(), update);
            countedEvents = Math.addExact(countedEvents, update.increment());
        }
        if (countedEvents != totalEventCount) {
            throw new IllegalArgumentException("Snapshot event total does not match update increments.");
        }

        updatesByNormalizedQuery = Collections.unmodifiableMap(copiedUpdates);
    }

    public static BatchSnapshot empty() {
        return new BatchSnapshot(Map.of(), 0);
    }

    public boolean isEmpty() {
        return updatesByNormalizedQuery.isEmpty();
    }

    public int uniqueQueryCount() {
        return updatesByNormalizedQuery.size();
    }

    public Collection<PendingSearchUpdate> updates() {
        return updatesByNormalizedQuery.values();
    }
}
