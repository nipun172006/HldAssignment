package com.hld.typeahead.api;

import com.hld.typeahead.cache.CacheInspection;
import com.hld.typeahead.cache.CacheInternalException;
import com.hld.typeahead.cache.CacheNodeStats;
import com.hld.typeahead.cache.DistributedSuggestionCache;
import com.hld.typeahead.cache.SuggestionCacheKey;
import com.hld.typeahead.cache.SuggestionCacheValue;
import com.hld.typeahead.normalization.NormalizedQuery;
import com.hld.typeahead.normalization.QueryNormalizer;
import com.hld.typeahead.normalization.QueryValidationException;
import com.hld.typeahead.suggestion.RankingMode;
import com.hld.typeahead.suggestion.SuggestionRequestException;
import java.time.Duration;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CacheDebugController {

    private final QueryNormalizer queryNormalizer;
    private final DistributedSuggestionCache suggestionCache;

    public CacheDebugController(QueryNormalizer queryNormalizer, DistributedSuggestionCache suggestionCache) {
        this.queryNormalizer = queryNormalizer;
        this.suggestionCache = suggestionCache;
    }

    @GetMapping("/cache/debug")
    public CacheDebugResponse debug(
            @RequestParam(value = "prefix", required = false) String rawPrefix,
            @RequestParam(value = "ranking", defaultValue = "overall") String rawRanking
    ) {
        if (rawPrefix == null) {
            throw new SuggestionRequestException(
                    SuggestionRequestException.MISSING_PREFIX,
                    "Query parameter prefix is required.");
        }

        NormalizedQuery normalizedQuery = normalizePrefix(rawPrefix);
        RankingMode rankingMode = RankingMode.parse(rawRanking);
        SuggestionCacheKey cacheKey = SuggestionCacheKey.forPrefix(rankingMode, normalizedQuery.normalizedQuery());
        CacheInspection<SuggestionCacheValue> inspection = suggestionCache.inspect(cacheKey.value());
        CacheNodeStats nodeStats = nodeStats(inspection.nodeName());

        return new CacheDebugResponse(
                rawPrefix,
                normalizedQuery.normalizedQuery(),
                rankingMode.apiValue(),
                cacheKey.value(),
                inspection.nodeName(),
                inspection.hit() ? "HIT" : "MISS",
                inspection.hit(),
                inspection.expired(),
                remainingSeconds(inspection),
                cachedSuggestionCount(inspection),
                CacheNodeStatsResponse.from(nodeStats)
        );
    }

    private NormalizedQuery normalizePrefix(String rawPrefix) {
        try {
            return queryNormalizer.normalize(rawPrefix);
        } catch (QueryValidationException ex) {
            throw SuggestionRequestException.invalidPrefix(prefixMessage(ex));
        }
    }

    private CacheNodeStats nodeStats(String nodeName) {
        return suggestionCache.stats().nodeStats().stream()
                .filter(stats -> stats.nodeName().equals(nodeName))
                .findFirst()
                .orElseThrow(() -> new CacheInternalException("Cache debug node stats are unavailable."));
    }

    private Long remainingSeconds(CacheInspection<SuggestionCacheValue> inspection) {
        return inspection.remainingTtl()
                .map(Duration::toSeconds)
                .orElse(null);
    }

    private int cachedSuggestionCount(CacheInspection<SuggestionCacheValue> inspection) {
        return inspection.value()
                .map(value -> value.suggestions().size() + value.trendingSuggestions().size())
                .orElse(0);
    }

    private String prefixMessage(QueryValidationException ex) {
        String message = ex.getMessage();
        if (message == null || message.isBlank()) {
            return "Prefix is invalid.";
        }
        return message.replace("Query", "Prefix").replace("query", "prefix");
    }
}
