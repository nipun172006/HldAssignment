package com.hld.typeahead.cache;

import java.time.Duration;
import java.util.Objects;
import java.util.Optional;

public record CacheLookup<V>(
        boolean hit,
        Optional<V> value,
        Optional<Duration> remainingTtl,
        String nodeName
) {

    public CacheLookup {
        Objects.requireNonNull(value, "value");
        Objects.requireNonNull(remainingTtl, "remainingTtl");
        Objects.requireNonNull(nodeName, "nodeName");
        if (nodeName.isBlank()) {
            throw new IllegalArgumentException("Cache node name must not be blank.");
        }
        if (hit) {
            if (value.isEmpty() || remainingTtl.isEmpty()) {
                throw new IllegalArgumentException("Cache hits must include a value and remaining TTL.");
            }
            if (remainingTtl.get().isNegative()) {
                throw new IllegalArgumentException("Remaining TTL must not be negative.");
            }
        }
    }

    public static <V> CacheLookup<V> hit(String nodeName, V value, Duration remainingTtl) {
        return new CacheLookup<>(
                true,
                Optional.of(Objects.requireNonNull(value, "value")),
                Optional.of(Objects.requireNonNull(remainingTtl, "remainingTtl")),
                nodeName
        );
    }

    public static <V> CacheLookup<V> miss(String nodeName) {
        return new CacheLookup<>(false, Optional.empty(), Optional.empty(), nodeName);
    }
}
