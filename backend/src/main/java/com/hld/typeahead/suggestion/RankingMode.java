package com.hld.typeahead.suggestion;

import java.util.Locale;

public enum RankingMode {
    OVERALL("overall"),
    TRENDING("trending");

    private final String apiValue;

    RankingMode(String apiValue) {
        this.apiValue = apiValue;
    }

    public String apiValue() {
        return apiValue;
    }

    public static RankingMode parse(String rawValue) {
        if (rawValue == null || rawValue.trim().isEmpty()) {
            return OVERALL;
        }

        String normalizedValue = rawValue.trim().toLowerCase(Locale.ROOT);
        for (RankingMode mode : values()) {
            if (mode.apiValue.equals(normalizedValue)) {
                return mode;
            }
        }

        throw SuggestionRequestException.unsupportedRanking();
    }
}
