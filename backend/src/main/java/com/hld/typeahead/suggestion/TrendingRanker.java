package com.hld.typeahead.suggestion;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class TrendingRanker {

    public List<TrendingSuggestion> rank(
            List<TrendingSuggestion> historicalCandidates,
            List<TrendingSuggestion> recentCandidates,
            double recencyWeight,
            int limit
    ) {
        Map<String, TrendingSuggestion> byNormalizedQuery = new LinkedHashMap<>();
        merge(byNormalizedQuery, historicalCandidates);
        merge(byNormalizedQuery, recentCandidates);

        return byNormalizedQuery.values().stream()
                .map(candidate -> scored(candidate, recencyWeight))
                .sorted(Comparator
                        .comparingDouble(TrendingSuggestion::score)
                        .reversed()
                        .thenComparing(TrendingSuggestion::normalizedQuery))
                .limit(limit)
                .toList();
    }

    private void merge(Map<String, TrendingSuggestion> candidates, List<TrendingSuggestion> incoming) {
        for (TrendingSuggestion suggestion : incoming) {
            candidates.merge(
                    suggestion.normalizedQuery(),
                    suggestion,
                    (existing, replacement) -> new TrendingSuggestion(
                            existing.query(),
                            existing.normalizedQuery(),
                            Math.max(existing.totalCount(), replacement.totalCount()),
                            Math.max(existing.recentCount(), replacement.recentCount()),
                            0.0
                    )
            );
        }
    }

    private TrendingSuggestion scored(TrendingSuggestion suggestion, double recencyWeight) {
        double score = Math.log1p(suggestion.totalCount())
                + recencyWeight * Math.log1p(suggestion.recentCount());
        return new TrendingSuggestion(
                suggestion.query(),
                suggestion.normalizedQuery(),
                suggestion.totalCount(),
                suggestion.recentCount(),
                score
        );
    }
}
