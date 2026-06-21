package com.hld.typeahead.suggestion;

import java.util.Objects;

public record Suggestion(
        String query,
        String normalizedQuery,
        long totalCount
) {

    public Suggestion {
        Objects.requireNonNull(query, "query");
        Objects.requireNonNull(normalizedQuery, "normalizedQuery");
        if (query.isBlank()) {
            throw new IllegalArgumentException("Suggestion query must not be blank.");
        }
        if (normalizedQuery.isBlank()) {
            throw new IllegalArgumentException("Suggestion normalized query must not be blank.");
        }
        if (totalCount < 0) {
            throw new IllegalArgumentException("Suggestion count must be non-negative.");
        }
    }
}
