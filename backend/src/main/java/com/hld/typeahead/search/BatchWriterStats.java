package com.hld.typeahead.search;

import java.time.Instant;

public record BatchWriterStats(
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
}
