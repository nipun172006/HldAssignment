package com.hld.typeahead.search;

import java.util.Objects;

public record PendingSearchUpdate(
        String displayQuery,
        String normalizedQuery,
        long increment
) {

    public PendingSearchUpdate {
        Objects.requireNonNull(displayQuery, "displayQuery");
        Objects.requireNonNull(normalizedQuery, "normalizedQuery");
        if (displayQuery.isBlank()) {
            throw new IllegalArgumentException("Display query must not be blank.");
        }
        if (normalizedQuery.isBlank()) {
            throw new IllegalArgumentException("Normalized query must not be blank.");
        }
        if (increment <= 0) {
            throw new IllegalArgumentException("Increment must be positive.");
        }
    }

    public PendingSearchUpdate addIncrement(long additionalIncrement) {
        if (additionalIncrement <= 0) {
            throw new IllegalArgumentException("Additional increment must be positive.");
        }
        return new PendingSearchUpdate(
                displayQuery,
                normalizedQuery,
                Math.addExact(increment, additionalIncrement)
        );
    }

    public PendingSearchUpdate mergeLater(PendingSearchUpdate laterUpdate) {
        Objects.requireNonNull(laterUpdate, "laterUpdate");
        if (!normalizedQuery.equals(laterUpdate.normalizedQuery())) {
            throw new IllegalArgumentException("Cannot merge different normalized queries.");
        }
        return addIncrement(laterUpdate.increment());
    }
}
