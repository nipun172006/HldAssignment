package com.hld.typeahead.api;

import com.hld.typeahead.search.BatchWriterStats;
import java.time.Instant;

public record BatchStatusResponse(
        boolean automaticWorkerRunning,
        long acceptedEvents,
        long pendingEvents,
        int uniqueBufferedQueries,
        long flushAttempts,
        long successfulFlushes,
        long failedFlushes,
        long persistedEvents,
        long aggregatedDatabaseUpdates,
        long writesAvoided,
        double writeReductionPercent,
        Instant lastSuccessfulFlushTime,
        Instant lastFailedFlushTime,
        String lastErrorMessage
) {

    public static BatchStatusResponse from(BatchWriterStats stats) {
        return new BatchStatusResponse(
                stats.automaticWorkerRunning(),
                stats.acceptedEvents(),
                stats.pendingEvents(),
                stats.uniqueBufferedQueries(),
                stats.flushAttempts(),
                stats.successfulFlushes(),
                stats.failedFlushes(),
                stats.persistedEvents(),
                stats.aggregatedDatabaseUpdates(),
                stats.writesAvoided(),
                stats.writeReductionPercent(),
                stats.lastSuccessfulFlushTime(),
                stats.lastFailedFlushTime(),
                stats.lastErrorMessage()
        );
    }
}
