package com.hld.typeahead.api;

import com.hld.typeahead.suggestion.Suggestion;
import com.hld.typeahead.suggestion.SuggestionResult;
import java.util.List;
import java.util.Objects;

public record SuggestionResponse(
        String prefix,
        String ranking,
        List<SuggestionItemResponse> suggestions,
        String source
) {

    public SuggestionResponse {
        Objects.requireNonNull(prefix, "prefix");
        Objects.requireNonNull(ranking, "ranking");
        Objects.requireNonNull(suggestions, "suggestions");
        Objects.requireNonNull(source, "source");
        suggestions = List.copyOf(suggestions);
    }

    public static SuggestionResponse from(SuggestionResult result) {
        return new SuggestionResponse(
                result.prefix(),
                result.rankingMode().apiValue(),
                result.suggestions().stream()
                        .map(SuggestionResponse::itemFrom)
                        .toList(),
                result.source()
        );
    }

    private static SuggestionItemResponse itemFrom(Suggestion suggestion) {
        return new SuggestionItemResponse(suggestion.query(), suggestion.totalCount());
    }
}
