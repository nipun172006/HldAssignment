package com.hld.typeahead.api;

import com.hld.typeahead.suggestion.GlobalTrendingResult;
import com.hld.typeahead.suggestion.TrendingSuggestion;
import java.util.List;
import java.util.Objects;

public record TrendingResponse(
        List<TrendingItemResponse> suggestions,
        String source
) {

    public TrendingResponse {
        Objects.requireNonNull(suggestions, "suggestions");
        Objects.requireNonNull(source, "source");
        suggestions = List.copyOf(suggestions);
    }

    public static TrendingResponse from(GlobalTrendingResult result) {
        return new TrendingResponse(
                result.suggestions().stream()
                        .map(TrendingResponse::itemFrom)
                        .toList(),
                result.source()
        );
    }

    private static TrendingItemResponse itemFrom(TrendingSuggestion suggestion) {
        return new TrendingItemResponse(
                suggestion.query(),
                suggestion.totalCount(),
                suggestion.recentCount(),
                suggestion.score()
        );
    }
}
