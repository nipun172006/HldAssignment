package com.hld.typeahead.api;

import com.hld.typeahead.cache.CacheInvalidationStats;
import com.hld.typeahead.cache.DistributedCacheStats;
import com.hld.typeahead.metrics.MetricsSnapshot;
import com.hld.typeahead.search.BatchWriterStats;
import java.util.List;

public record MetricsResponse(
        String cacheBackend,
        int redisNodeCount,
        long suggestionRequests,
        long overallSuggestionRequests,
        long trendingSuggestionRequests,
        long globalTrendingRequests,
        long cacheHits,
        long cacheMisses,
        double cacheHitRate,
        long cacheExpirations,
        long cacheEvictions,
        long cacheSets,
        long cacheErrors,
        List<CacheNodeStatsResponse> cacheNodes,
        long databaseSuggestionReads,
        long trendingDatabaseReads,
        long searchEventsAccepted,
        long pendingSearchEvents,
        long successfulBatchFlushes,
        long failedBatchFlushes,
        long persistedSearchEvents,
        long aggregatedQueryUpdates,
        long writesAvoided,
        double writeReductionPercent,
        long successfulInvalidationCalls,
        long failedInvalidationCalls,
        long physicalCacheEntriesRemoved,
        double averageSuggestionLatencyMillis,
        long p95SuggestionLatencyMillis,
        long maximumRecordedSuggestionLatencyMillis,
        long latencySampleCount,
        String databaseWriteNote
) {

    public static MetricsResponse from(
            MetricsSnapshot metrics,
            DistributedCacheStats cache,
            BatchWriterStats batch,
            CacheInvalidationStats invalidation,
            String cacheBackend
    ) {
        return new MetricsResponse(
                cacheBackend,
                cache.physicalNodeCount(),
                metrics.suggestionRequests(),
                metrics.overallSuggestionRequests(),
                metrics.trendingSuggestionRequests(),
                metrics.globalTrendingRequests(),
                cache.totalHits(),
                cache.totalMisses(),
                percent(cache.totalHits(), cache.totalHits() + cache.totalMisses()),
                cache.totalExpirations(),
                cache.totalEvictions(),
                cache.totalSets(),
                cache.totalErrors(),
                cache.nodeStats().stream().map(CacheNodeStatsResponse::from).toList(),
                metrics.databaseSuggestionReads(),
                metrics.trendingDatabaseReads(),
                batch.acceptedEvents(),
                batch.pendingEvents(),
                batch.successfulFlushes(),
                batch.failedFlushes(),
                batch.persistedEvents(),
                batch.aggregatedDatabaseUpdates(),
                batch.writesAvoided(),
                batch.writeReductionPercent(),
                invalidation.successfulInvalidations(),
                invalidation.failedInvalidations(),
                invalidation.physicalEntriesRemoved(),
                metrics.averageSuggestionLatencyMillis(),
                metrics.p95SuggestionLatencyMillis(),
                metrics.maximumRecordedSuggestionLatencyMillis(),
                metrics.latencySampleCount(),
                "Database-write metrics are logical application updates, not low-level SQLite page writes."
        );
    }

    private static double percent(long numerator, long denominator) {
        if (denominator == 0) {
            return 0.0;
        }
        return Math.round((numerator * 1000.0 / denominator)) / 10.0;
    }
}
