package com.hld.typeahead.metrics;

public record MetricsSnapshot(
        long suggestionRequests,
        long overallSuggestionRequests,
        long trendingSuggestionRequests,
        long globalTrendingRequests,
        long databaseSuggestionReads,
        long trendingDatabaseReads,
        double averageSuggestionLatencyMillis,
        long p95SuggestionLatencyMillis,
        long maximumRecordedSuggestionLatencyMillis,
        long latencySampleCount
) {
}
