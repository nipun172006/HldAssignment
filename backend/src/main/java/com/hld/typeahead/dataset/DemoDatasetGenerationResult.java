package com.hld.typeahead.dataset;

import java.nio.file.Path;

public record DemoDatasetGenerationResult(
        Path outputPath,
        int requestedRows,
        int generatedUniqueRows,
        long seed,
        long minimumCount,
        long maximumCount,
        long elapsedMilliseconds
) {
    public String toDisplayString() {
        return """
                Development-only demo dataset generated
                Output path: %s
                Requested rows: %d
                Generated unique rows: %d
                Seed: %d
                Minimum count: %d
                Maximum count: %d
                Elapsed milliseconds: %d
                Warning: this CSV is deterministic development data, not a production or open-source dataset source.
                """.formatted(
                outputPath,
                requestedRows,
                generatedUniqueRows,
                seed,
                minimumCount,
                maximumCount,
                elapsedMilliseconds
        );
    }
}
