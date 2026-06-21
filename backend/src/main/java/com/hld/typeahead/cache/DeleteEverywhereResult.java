package com.hld.typeahead.cache;

import java.util.Objects;

public record DeleteEverywhereResult(
        String key,
        int physicalEntriesRemoved
) {

    public DeleteEverywhereResult {
        Objects.requireNonNull(key, "key");
        if (key.isBlank()) {
            throw new IllegalArgumentException("Cache key must not be blank.");
        }
        if (physicalEntriesRemoved < 0) {
            throw new IllegalArgumentException("Physical entries removed must not be negative.");
        }
    }
}
