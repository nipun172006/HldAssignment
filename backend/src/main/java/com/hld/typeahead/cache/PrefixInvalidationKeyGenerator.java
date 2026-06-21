package com.hld.typeahead.cache;

import com.hld.typeahead.suggestion.RankingMode;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class PrefixInvalidationKeyGenerator {

    public List<String> prefixes(String normalizedQuery) {
        String query = requireNormalizedQuery(normalizedQuery);
        int[] codePoints = query.codePoints().toArray();
        List<String> prefixes = new ArrayList<>(codePoints.length);
        for (int length = 1; length <= codePoints.length; length++) {
            prefixes.add(new String(codePoints, 0, length));
        }
        return List.copyOf(prefixes);
    }

    public Set<String> uniquePrefixes(Collection<String> normalizedQueries) {
        Objects.requireNonNull(normalizedQueries, "normalizedQueries");
        LinkedHashSet<String> prefixes = new LinkedHashSet<>();
        for (String normalizedQuery : normalizedQueries) {
            prefixes.addAll(prefixes(normalizedQuery));
        }
        return Collections.unmodifiableSet(prefixes);
    }

    public Set<String> cacheKeysForOverall(Collection<String> normalizedQueries) {
        return cacheKeysFor(RankingMode.OVERALL, normalizedQueries);
    }

    public Set<String> cacheKeysForAllSuggestionRankings(Collection<String> normalizedQueries) {
        LinkedHashSet<String> keys = new LinkedHashSet<>();
        keys.addAll(cacheKeysFor(RankingMode.OVERALL, normalizedQueries));
        keys.addAll(cacheKeysFor(RankingMode.TRENDING, normalizedQueries));
        return Collections.unmodifiableSet(keys);
    }

    public Set<String> cacheKeysFor(RankingMode rankingMode, Collection<String> normalizedQueries) {
        Objects.requireNonNull(rankingMode, "rankingMode");
        LinkedHashSet<String> keys = new LinkedHashSet<>();
        for (String prefix : uniquePrefixes(normalizedQueries)) {
            keys.add(SuggestionCacheKey.forPrefix(rankingMode, prefix).value());
        }
        return Collections.unmodifiableSet(keys);
    }

    private String requireNormalizedQuery(String normalizedQuery) {
        Objects.requireNonNull(normalizedQuery, "normalizedQuery");
        if (normalizedQuery.isBlank()) {
            throw new IllegalArgumentException("Normalized query must not be blank.");
        }
        return normalizedQuery;
    }
}
