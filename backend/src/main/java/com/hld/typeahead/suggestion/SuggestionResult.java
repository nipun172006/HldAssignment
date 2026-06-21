package com.hld.typeahead.suggestion;

import java.util.List;
import java.util.Objects;

public record SuggestionResult(
        String prefix,
        RankingMode rankingMode,
        List<Suggestion> suggestions,
        String source
) {

    public SuggestionResult {
        Objects.requireNonNull(prefix, "prefix");
        Objects.requireNonNull(rankingMode, "rankingMode");
        Objects.requireNonNull(suggestions, "suggestions");
        Objects.requireNonNull(source, "source");
        suggestions = List.copyOf(suggestions);
    }
}
