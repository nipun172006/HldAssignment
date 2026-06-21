package com.hld.typeahead.search;

public record BufferState(
        long pendingEventCount,
        int uniqueBufferedQueries
) {
}
