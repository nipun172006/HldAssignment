package com.hld.typeahead.suggestion;

import com.hld.typeahead.cache.CacheLookup;
import com.hld.typeahead.cache.DistributedSuggestionCache;
import com.hld.typeahead.cache.SuggestionCacheKey;
import com.hld.typeahead.cache.SuggestionCacheValue;
import com.hld.typeahead.config.AppProperties;
import com.hld.typeahead.metrics.ApplicationMetricsService;
import com.hld.typeahead.normalization.NormalizedQuery;
import com.hld.typeahead.normalization.QueryNormalizer;
import com.hld.typeahead.normalization.QueryValidationException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class SuggestionService {

    public static final int MAX_SUGGESTIONS = 10;
    public static final String DATABASE_SOURCE = "database";
    public static final String CACHE_SOURCE = "cache";

    private final QueryNormalizer queryNormalizer;
    private final SuggestionRepository suggestionRepository;
    private final DistributedSuggestionCache suggestionCache;
    private final TrendingRanker trendingRanker;
    private final AppProperties.Trending trendingProperties;
    private final Clock clock;
    private final ApplicationMetricsService metricsService;

    public SuggestionService(
            QueryNormalizer queryNormalizer,
            SuggestionRepository suggestionRepository,
            DistributedSuggestionCache suggestionCache,
            TrendingRanker trendingRanker,
            AppProperties appProperties,
            Clock clock,
            ApplicationMetricsService metricsService
    ) {
        this.queryNormalizer = queryNormalizer;
        this.suggestionRepository = suggestionRepository;
        this.suggestionCache = suggestionCache;
        this.trendingRanker = trendingRanker;
        this.trendingProperties = appProperties.trending();
        this.clock = clock;
        this.metricsService = metricsService;
    }

    public SuggestionResult suggest(String rawPrefix, String rawRanking) {
        long startedNanos = System.nanoTime();
        if (rawPrefix == null) {
            throw SuggestionRequestException.missingPrefix();
        }

        NormalizedQuery normalizedQuery = normalizePrefix(rawPrefix);
        RankingMode rankingMode = RankingMode.parse(rawRanking);
        metricsService.recordSuggestionRequest(rankingMode);
        try {
            return switch (rankingMode) {
                case OVERALL -> suggestOverall(normalizedQuery.normalizedQuery(), rankingMode);
                case TRENDING -> suggestTrending(normalizedQuery.normalizedQuery(), rankingMode);
            };
        } finally {
            metricsService.recordSuggestionLatencyNanos(System.nanoTime() - startedNanos);
        }
    }

    private SuggestionResult suggestOverall(String normalizedPrefix, RankingMode rankingMode) {
        SuggestionCacheKey cacheKey = SuggestionCacheKey.forPrefix(rankingMode, normalizedPrefix);
        CacheLookup<SuggestionCacheValue> lookup = suggestionCache.get(cacheKey.value());
        if (lookup.hit()) {
            return new SuggestionResult(
                    normalizedPrefix,
                    rankingMode,
                    lookup.value().orElseThrow().suggestions(),
                    CACHE_SOURCE
            );
        }

        List<Suggestion> suggestions = suggestionRepository.findOverallSuggestions(
                        normalizedPrefix,
                        MAX_SUGGESTIONS
                ).stream()
                .limit(MAX_SUGGESTIONS)
                .toList();
        metricsService.recordDatabaseSuggestionRead();
        suggestionCache.set(cacheKey.value(), new SuggestionCacheValue(suggestions));
        return new SuggestionResult(normalizedPrefix, rankingMode, suggestions, DATABASE_SOURCE);
    }

    private SuggestionResult suggestTrending(String normalizedPrefix, RankingMode rankingMode) {
        SuggestionCacheKey cacheKey = SuggestionCacheKey.forPrefix(rankingMode, normalizedPrefix);
        CacheLookup<SuggestionCacheValue> lookup = suggestionCache.get(cacheKey.value());
        if (lookup.hit()) {
            return new SuggestionResult(
                    normalizedPrefix,
                    rankingMode,
                    lookup.value().orElseThrow().trendingSuggestions().stream()
                            .map(TrendingSuggestion::toSuggestion)
                            .toList(),
                    CACHE_SOURCE
            );
        }

        List<TrendingSuggestion> suggestions = findTrendingSuggestions(normalizedPrefix, MAX_SUGGESTIONS);
        metricsService.recordTrendingDatabaseRead();
        suggestionCache.set(cacheKey.value(), SuggestionCacheValue.forTrending(suggestions));
        return new SuggestionResult(
                normalizedPrefix,
                rankingMode,
                suggestions.stream().map(TrendingSuggestion::toSuggestion).toList(),
                DATABASE_SOURCE
        );
    }

    public List<TrendingSuggestion> findTrendingSuggestions(String normalizedPrefix, int limit) {
        Instant windowStart = clock.instant().minus(Duration.ofHours(trendingProperties.windowHours()));
        int candidateLimit = Math.max(limit, trendingProperties.candidateLimit());
        return trendingRanker.rank(
                suggestionRepository.findHistoricalTrendingCandidates(normalizedPrefix, windowStart, candidateLimit),
                suggestionRepository.findRecentTrendingCandidates(normalizedPrefix, windowStart, candidateLimit),
                trendingProperties.recencyWeight(),
                limit
        );
    }

    private NormalizedQuery normalizePrefix(String rawPrefix) {
        try {
            return queryNormalizer.normalize(rawPrefix);
        } catch (QueryValidationException ex) {
            throw SuggestionRequestException.invalidPrefix(prefixMessage(ex));
        }
    }

    private String prefixMessage(QueryValidationException ex) {
        String message = ex.getMessage();
        if (message == null || message.isBlank()) {
            return "Prefix is invalid.";
        }
        return message.replace("Query", "Prefix").replace("query", "prefix");
    }
}
