package com.hld.typeahead.cache;

import com.hld.typeahead.suggestion.Suggestion;
import com.hld.typeahead.suggestion.TrendingSuggestion;
import java.util.List;
import java.util.Objects;

public record SuggestionCacheValue(
        List<Suggestion> suggestions,
        List<TrendingSuggestion> trendingSuggestions
) {

    public SuggestionCacheValue {
        Objects.requireNonNull(suggestions, "suggestions");
        Objects.requireNonNull(trendingSuggestions, "trendingSuggestions");
        suggestions = List.copyOf(suggestions);
        trendingSuggestions = List.copyOf(trendingSuggestions);
    }

    public SuggestionCacheValue(List<Suggestion> suggestions) {
        this(suggestions, List.of());
    }

    public static SuggestionCacheValue forTrending(List<TrendingSuggestion> suggestions) {
        return new SuggestionCacheValue(List.of(), suggestions);
    }
}
