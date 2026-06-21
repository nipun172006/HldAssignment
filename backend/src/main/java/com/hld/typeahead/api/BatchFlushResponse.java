package com.hld.typeahead.api;

import com.hld.typeahead.search.BatchFlushResult;

public record BatchFlushResponse(
        boolean flushed,
        boolean success,
        String reason,
        long events,
        long uniqueQueries,
        long databaseUpdates,
        long writesAvoided,
        double writeReductionPercent,
        long remainingPendingEvents,
        String failureMessage
) {

    public static BatchFlushResponse from(BatchFlushResult result) {
        return new BatchFlushResponse(
                result.flushed(),
                result.success(),
                result.reason(),
                result.events(),
                result.uniqueQueries(),
                result.databaseUpdates(),
                result.writesAvoided(),
                result.writeReductionPercent(),
                result.remainingPendingEvents(),
                result.failureMessage()
        );
    }
}
