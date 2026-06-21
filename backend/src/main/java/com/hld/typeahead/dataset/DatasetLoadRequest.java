package com.hld.typeahead.dataset;

import java.nio.file.Path;

public record DatasetLoadRequest(
        Path csvPath,
        Path databasePath,
        DatasetLoadMode mode,
        int batchSize,
        int queryMaxLength,
        int busyTimeoutMs
) {
    public DatasetLoadRequest {
        if (csvPath == null) {
            throw new IllegalArgumentException("CSV path is required.");
        }
        if (databasePath == null) {
            throw new IllegalArgumentException("Database path is required.");
        }
        if (mode == null) {
            throw new IllegalArgumentException("Load mode is required.");
        }
        if (batchSize <= 0) {
            throw new IllegalArgumentException("Batch size must be positive.");
        }
        if (queryMaxLength <= 0) {
            throw new IllegalArgumentException("Query maximum length must be positive.");
        }
        if (busyTimeoutMs < 0) {
            throw new IllegalArgumentException("Database busy timeout must be non-negative.");
        }
    }
}
