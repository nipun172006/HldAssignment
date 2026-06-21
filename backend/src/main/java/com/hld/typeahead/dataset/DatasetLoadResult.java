package com.hld.typeahead.dataset;

import java.nio.file.Path;
import java.util.List;

public record DatasetLoadResult(
        Path inputFile,
        Path databaseFile,
        DatasetLoadMode mode,
        long rowsRead,
        long validRows,
        long invalidRows,
        long duplicateRowsAggregated,
        long uniqueQueriesInInput,
        long rowsInsertedOrAffected,
        long finalDatabaseQueryCount,
        long elapsedMilliseconds,
        List<String> invalidRowMessages
) {
    public DatasetLoadResult {
        invalidRowMessages = List.copyOf(invalidRowMessages);
    }

    public String toDisplayString(int batchSize) {
        return """
                Dataset load result
                Input file: %s
                Database file: %s
                Mode: %s
                Batch size: %d
                Rows read: %d
                Valid rows: %d
                Invalid rows: %d
                Duplicate rows aggregated: %d
                Unique input queries: %d
                Rows inserted or affected: %d
                Final database query count: %d
                Elapsed milliseconds: %d
                Invalid row samples: %s
                """.formatted(
                inputFile,
                databaseFile,
                mode.cliValue(),
                batchSize,
                rowsRead,
                validRows,
                invalidRows,
                duplicateRowsAggregated,
                uniqueQueriesInInput,
                rowsInsertedOrAffected,
                finalDatabaseQueryCount,
                elapsedMilliseconds,
                invalidRowMessages.isEmpty() ? "[]" : invalidRowMessages
        );
    }
}
