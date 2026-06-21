package com.hld.typeahead.suggestion;

import com.hld.typeahead.cache.CacheLookup;
import com.hld.typeahead.cache.DistributedSuggestionCache;
import com.hld.typeahead.cache.SuggestionCacheKey;
import com.hld.typeahead.cache.SuggestionCacheValue;
import com.hld.typeahead.config.AppProperties;
import com.hld.typeahead.metrics.ApplicationMetricsService;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class GlobalTrendingService {

    public static final int DEFAULT_LIMIT = 10;
    public static final int SAFE_MAX_LIMIT = 20;

    private final SuggestionRepository suggestionRepository;
    private final DistributedSuggestionCache suggestionCache;
    private final TrendingRanker trendingRanker;
    private final AppProperties.Trending trendingProperties;
    private final Clock clock;
    private final ApplicationMetricsService metricsService;

    public GlobalTrendingService(
            SuggestionRepository suggestionRepository,
            DistributedSuggestionCache suggestionCache,
            TrendingRanker trendingRanker,
            AppProperties appProperties,
            Clock clock,
            ApplicationMetricsService metricsService
    ) {
        this.suggestionRepository = suggestionRepository;
        this.suggestionCache = suggestionCache;
        this.trendingRanker = trendingRanker;
        this.trendingProperties = appProperties.trending();
        this.clock = clock;
        this.metricsService = metricsService;
    }

    public GlobalTrendingResult trending(Integer requestedLimit) {
        int limit = normalizeLimit(requestedLimit);
        metricsService.recordGlobalTrendingRequest();
        String cacheKey = SuggestionCacheKey.globalTrending().value();
        CacheLookup<SuggestionCacheValue> lookup = suggestionCache.get(cacheKey);
        if (lookup.hit()) {
            return new GlobalTrendingResult(
                    lookup.value().orElseThrow().trendingSuggestions().stream()
                            .limit(limit)
                            .toList(),
                    SuggestionService.CACHE_SOURCE
            );
        }

        Instant windowStart = clock.instant().minus(Duration.ofHours(trendingProperties.windowHours()));
        int candidateLimit = Math.max(SAFE_MAX_LIMIT, trendingProperties.candidateLimit());
        List<TrendingSuggestion> suggestions = trendingRanker.rank(
                suggestionRepository.findGlobalHistoricalCandidates(windowStart, candidateLimit),
                suggestionRepository.findGlobalRecentCandidates(windowStart, candidateLimit),
                trendingProperties.recencyWeight(),
                SAFE_MAX_LIMIT
        );
        metricsService.recordTrendingDatabaseRead();
        suggestionCache.set(cacheKey, SuggestionCacheValue.forTrending(suggestions));
        return new GlobalTrendingResult(suggestions.stream().limit(limit).toList(), SuggestionService.DATABASE_SOURCE);
    }

    private int normalizeLimit(Integer requestedLimit) {
        if (requestedLimit == null) {
            return DEFAULT_LIMIT;
        }
        if (requestedLimit <= 0) {
            throw SuggestionRequestException.invalidLimit("Limit must be positive.");
        }
        if (requestedLimit > SAFE_MAX_LIMIT) {
            throw SuggestionRequestException.invalidLimit("Limit must be at most " + SAFE_MAX_LIMIT + ".");
        }
        return requestedLimit;
    }
}
