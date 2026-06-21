package com.hld.typeahead.cache;

import java.time.Instant;
import java.util.Objects;

public record CacheEntry<V>(
        V value,
        Instant createdAt,
        Instant expiresAt
) {

    public CacheEntry {
        Objects.requireNonNull(value, "value");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(expiresAt, "expiresAt");
        if (!expiresAt.isAfter(createdAt)) {
            throw new IllegalArgumentException("Cache expiration must be after creation time.");
        }
    }

    public boolean isExpired(Instant now) {
        Objects.requireNonNull(now, "now");
        return !expiresAt.isAfter(now);
    }
}
