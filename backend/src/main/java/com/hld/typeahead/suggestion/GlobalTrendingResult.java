package com.hld.typeahead.suggestion;

import java.util.List;
import java.util.Objects;

public record GlobalTrendingResult(
        List<TrendingSuggestion> suggestions,
        String source
) {

    public GlobalTrendingResult {
        Objects.requireNonNull(suggestions, "suggestions");
        Objects.requireNonNull(source, "source");
        suggestions = List.copyOf(suggestions);
    }
}
