package com.hld.typeahead.search;

import java.util.Objects;

public record BatchFlushResult(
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

    public BatchFlushResult {
        Objects.requireNonNull(reason, "reason");
    }

    public static BatchFlushResult empty(FlushReason reason, long remainingPendingEvents) {
        return new BatchFlushResult(
                false,
                true,
                reason.apiValue(),
                0,
                0,
                0,
                0,
                0.0,
                remainingPendingEvents,
                null
        );
    }

    public static BatchFlushResult success(
            FlushReason reason,
            long events,
            long uniqueQueries,
            long remainingPendingEvents
    ) {
        long writesAvoided = Math.max(0, events - uniqueQueries);
        return new BatchFlushResult(
                true,
                true,
                reason.apiValue(),
                events,
                uniqueQueries,
                uniqueQueries,
                writesAvoided,
                percent(writesAvoided, events),
                remainingPendingEvents,
                null
        );
    }

    public static BatchFlushResult failure(
            FlushReason reason,
            long events,
            long uniqueQueries,
            long remainingPendingEvents,
            String failureMessage
    ) {
        return new BatchFlushResult(
                true,
                false,
                reason.apiValue(),
                events,
                uniqueQueries,
                0,
                0,
                0.0,
                remainingPendingEvents,
                failureMessage
        );
    }

    static double percent(long writesAvoided, long events) {
        if (events <= 0) {
            return 0.0;
        }
        return (writesAvoided * 100.0) / events;
    }
}
