package com.hld.typeahead.cache;

import java.time.Duration;
import java.util.Objects;
import java.util.Optional;

public record CacheInspection<V>(
        String nodeName,
        boolean keyPresent,
        boolean hit,
        boolean expired,
        Optional<V> value,
        Optional<Duration> remainingTtl
) {

    public CacheInspection {
        Objects.requireNonNull(nodeName, "nodeName");
        Objects.requireNonNull(value, "value");
        Objects.requireNonNull(remainingTtl, "remainingTtl");
        if (nodeName.isBlank()) {
            throw new IllegalArgumentException("Cache node name must not be blank.");
        }
        if (hit && (value.isEmpty() || remainingTtl.isEmpty())) {
            throw new IllegalArgumentException("Cache inspection hits must include value and TTL.");
        }
        if (hit && expired) {
            throw new IllegalArgumentException("A cache inspection cannot be both hit and expired.");
        }
    }

    public static <V> CacheInspection<V> hit(String nodeName, V value, Duration remainingTtl) {
        return new CacheInspection<>(
                nodeName,
                true,
                true,
                false,
                Optional.of(Objects.requireNonNull(value, "value")),
                Optional.of(Objects.requireNonNull(remainingTtl, "remainingTtl"))
        );
    }

    public static <V> CacheInspection<V> miss(String nodeName) {
        return new CacheInspection<>(nodeName, false, false, false, Optional.empty(), Optional.empty());
    }

    public static <V> CacheInspection<V> expired(String nodeName) {
        return new CacheInspection<>(nodeName, true, false, true, Optional.empty(), Optional.empty());
    }
}
