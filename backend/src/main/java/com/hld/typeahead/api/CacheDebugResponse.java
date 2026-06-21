package com.hld.typeahead.api;

public record CacheDebugResponse(
        String rawPrefix,
        String normalizedPrefix,
        String ranking,
        String cacheKey,
        String node,
        String status,
        boolean hit,
        boolean expired,
        Long remainingTtlSeconds,
        int cachedSuggestionCount,
        CacheNodeStatsResponse nodeStats
) {
}
