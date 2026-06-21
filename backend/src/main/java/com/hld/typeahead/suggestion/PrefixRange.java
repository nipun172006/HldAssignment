package com.hld.typeahead.suggestion;

import java.util.Objects;
import java.util.Optional;

public record PrefixRange(
        String lowerBound,
        Optional<String> upperExclusiveBound
) {

    public PrefixRange {
        Objects.requireNonNull(lowerBound, "lowerBound");
        Objects.requireNonNull(upperExclusiveBound, "upperExclusiveBound");
        if (lowerBound.isEmpty()) {
            throw new IllegalArgumentException("Prefix must not be empty.");
        }
    }

    public static PrefixRange forPrefix(String prefix) {
        if (prefix == null || prefix.isEmpty()) {
            throw new IllegalArgumentException("Prefix must not be empty.");
        }

        int[] codePoints = prefix.codePoints().toArray();
        for (int index = codePoints.length - 1; index >= 0; index--) {
            if (codePoints[index] < Character.MAX_CODE_POINT) {
                codePoints[index]++;
                return new PrefixRange(prefix, Optional.of(new String(codePoints, 0, index + 1)));
            }
        }

        return new PrefixRange(prefix, Optional.empty());
    }
}
