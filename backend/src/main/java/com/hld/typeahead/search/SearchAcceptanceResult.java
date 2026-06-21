package com.hld.typeahead.search;

public record SearchAcceptanceResult(
        long pendingEvents,
        int uniqueBufferedQueries
) {
}
