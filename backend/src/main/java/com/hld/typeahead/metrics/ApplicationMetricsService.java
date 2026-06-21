package com.hld.typeahead.metrics;

import com.hld.typeahead.config.AppProperties;
import com.hld.typeahead.suggestion.RankingMode;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Component;

@Component
public class ApplicationMetricsService {

    private final int latencySampleLimit;
    private final AtomicLong suggestionRequests = new AtomicLong();
    private final AtomicLong overallSuggestionRequests = new AtomicLong();
    private final AtomicLong trendingSuggestionRequests = new AtomicLong();
    private final AtomicLong globalTrendingRequests = new AtomicLong();
    private final AtomicLong databaseSuggestionReads = new AtomicLong();
    private final AtomicLong trendingDatabaseReads = new AtomicLong();
    private final ArrayDeque<Long> suggestionLatencyMillis = new ArrayDeque<>();

    public ApplicationMetricsService(AppProperties appProperties) {
        this.latencySampleLimit = appProperties.metrics().latencySampleLimit();
    }

    public void recordSuggestionRequest(RankingMode rankingMode) {
        suggestionRequests.incrementAndGet();
        if (rankingMode == RankingMode.TRENDING) {
            trendingSuggestionRequests.incrementAndGet();
        } else {
            overallSuggestionRequests.incrementAndGet();
        }
    }

    public void recordGlobalTrendingRequest() {
        globalTrendingRequests.incrementAndGet();
    }

    public void recordDatabaseSuggestionRead() {
        databaseSuggestionReads.incrementAndGet();
    }

    public void recordTrendingDatabaseRead() {
        trendingDatabaseReads.incrementAndGet();
    }

    public void recordSuggestionLatencyNanos(long latencyNanos) {
        long millis = TimeUnit.NANOSECONDS.toMillis(Math.max(0, latencyNanos));
        synchronized (suggestionLatencyMillis) {
            suggestionLatencyMillis.addLast(millis);
            while (suggestionLatencyMillis.size() > latencySampleLimit) {
                suggestionLatencyMillis.removeFirst();
            }
        }
    }

    public MetricsSnapshot snapshot() {
        List<Long> samples;
        synchronized (suggestionLatencyMillis) {
            samples = new ArrayList<>(suggestionLatencyMillis);
        }
        Collections.sort(samples);
        long sampleCount = samples.size();
        double average = samples.stream().mapToLong(Long::longValue).average().orElse(0.0);
        long p95 = percentile(samples, 0.95);
        long max = samples.isEmpty() ? 0 : samples.getLast();

        return new MetricsSnapshot(
                suggestionRequests.get(),
                overallSuggestionRequests.get(),
                trendingSuggestionRequests.get(),
                globalTrendingRequests.get(),
                databaseSuggestionReads.get(),
                trendingDatabaseReads.get(),
                average,
                p95,
                max,
                sampleCount
        );
    }

    public void reset() {
        suggestionRequests.set(0);
        overallSuggestionRequests.set(0);
        trendingSuggestionRequests.set(0);
        globalTrendingRequests.set(0);
        databaseSuggestionReads.set(0);
        trendingDatabaseReads.set(0);
        synchronized (suggestionLatencyMillis) {
            suggestionLatencyMillis.clear();
        }
    }

    private long percentile(List<Long> samples, double percentile) {
        if (samples.isEmpty()) {
            return 0;
        }
        int index = (int) Math.ceil(percentile * samples.size()) - 1;
        return samples.get(Math.max(0, Math.min(index, samples.size() - 1)));
    }
}
