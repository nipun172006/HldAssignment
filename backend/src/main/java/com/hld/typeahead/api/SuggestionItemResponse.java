package com.hld.typeahead.api;

public record SuggestionItemResponse(
        String query,
        long count
) {
}
