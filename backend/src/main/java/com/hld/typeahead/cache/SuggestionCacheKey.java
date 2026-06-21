package com.hld.typeahead.cache;

import com.hld.typeahead.suggestion.RankingMode;
import java.util.Objects;

public record SuggestionCacheKey(
        String value
) {

    public SuggestionCacheKey {
        Objects.requireNonNull(value, "value");
        if (value.isBlank()) {
            throw new IllegalArgumentException("Suggestion cache key must not be blank.");
        }
    }

    public static SuggestionCacheKey forPrefix(RankingMode rankingMode, String normalizedPrefix) {
        Objects.requireNonNull(rankingMode, "rankingMode");
        Objects.requireNonNull(normalizedPrefix, "normalizedPrefix");
        if (normalizedPrefix.isBlank()) {
            throw new IllegalArgumentException("Normalized prefix must not be blank.");
        }
        return new SuggestionCacheKey("suggest:" + rankingMode.apiValue() + ":" + normalizedPrefix);
    }

    public static SuggestionCacheKey globalTrending() {
        return new SuggestionCacheKey("suggest:trending:global");
    }
}
