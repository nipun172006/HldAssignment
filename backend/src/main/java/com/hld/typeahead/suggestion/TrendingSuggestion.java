package com.hld.typeahead.suggestion;

import java.util.Objects;

public record TrendingSuggestion(
        String query,
        String normalizedQuery,
        long totalCount,
        long recentCount,
        double score
) {

    public TrendingSuggestion {
        Objects.requireNonNull(query, "query");
        Objects.requireNonNull(normalizedQuery, "normalizedQuery");
        if (query.isBlank() || normalizedQuery.isBlank()) {
            throw new IllegalArgumentException("Trending query values must not be blank.");
        }
        if (totalCount < 0 || recentCount < 0) {
            throw new IllegalArgumentException("Trending counts must not be negative.");
        }
    }

    public Suggestion toSuggestion() {
        return new Suggestion(query, normalizedQuery, totalCount);
    }
}
