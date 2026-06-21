package com.hld.typeahead.search;

public record BufferAddResult(
        long pendingEventCount,
        int uniqueBufferedQueries
) {
}
