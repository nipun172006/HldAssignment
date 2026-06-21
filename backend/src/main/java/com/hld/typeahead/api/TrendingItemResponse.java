package com.hld.typeahead.api;

public record TrendingItemResponse(
        String query,
        long totalCount,
        long recentCount,
        double score
) {
}
