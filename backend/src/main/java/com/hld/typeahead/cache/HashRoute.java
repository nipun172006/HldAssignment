package com.hld.typeahead.cache;

import java.math.BigInteger;
import java.util.Objects;

public record HashRoute(
        String key,
        BigInteger keyHash,
        BigInteger ringPosition,
        String nodeName
) {

    public HashRoute {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(keyHash, "keyHash");
        Objects.requireNonNull(ringPosition, "ringPosition");
        Objects.requireNonNull(nodeName, "nodeName");
        if (key.isBlank()) {
            throw new IllegalArgumentException("Route key must not be blank.");
        }
        if (nodeName.isBlank()) {
            throw new IllegalArgumentException("Route node name must not be blank.");
        }
    }
}
