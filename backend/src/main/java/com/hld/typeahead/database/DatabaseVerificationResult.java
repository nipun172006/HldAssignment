package com.hld.typeahead.database;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

public record DatabaseVerificationResult(
        Path databasePath,
        boolean fileExists,
        long totalQueries,
        long minimumTotalCount,
        long maximumTotalCount,
        long recentActivityRows,
        Map<String, Boolean> requiredTables,
        Map<String, Boolean> requiredIndexes,
        String journalMode,
        String integrityCheck,
        Map<String, List<SampleRow>> sampleRows
) {
    public DatabaseVerificationResult {
        requiredTables = Map.copyOf(requiredTables);
        requiredIndexes = Map.copyOf(requiredIndexes);
        sampleRows = Map.copyOf(sampleRows);
    }

    public String toDisplayString() {
        StringBuilder builder = new StringBuilder();
        builder.append("Database verification result\n");
        builder.append("Database path: ").append(databasePath).append('\n');
        builder.append("File exists: ").append(fileExists).append('\n');
        builder.append("Total queries: ").append(totalQueries).append('\n');
        builder.append("Minimum total count: ").append(minimumTotalCount).append('\n');
        builder.append("Maximum total count: ").append(maximumTotalCount).append('\n');
        builder.append("Recent activity rows: ").append(recentActivityRows).append('\n');
        builder.append("Required tables: ").append(requiredTables).append('\n');
        builder.append("Required indexes: ").append(requiredIndexes).append('\n');
        builder.append("Journal mode: ").append(journalMode).append('\n');
        builder.append("Integrity check: ").append(integrityCheck).append('\n');
        builder.append("Sample prefixes:\n");
        sampleRows.forEach((prefix, rows) -> builder.append("  ")
                .append(prefix)
                .append(": ")
                .append(rows)
                .append('\n'));
        return builder.toString();
    }

    public record SampleRow(
            String query,
            String normalizedQuery,
            long totalCount
    ) {
    }
}
