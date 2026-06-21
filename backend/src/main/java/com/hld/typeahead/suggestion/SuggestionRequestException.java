package com.hld.typeahead.suggestion;

public class SuggestionRequestException extends RuntimeException {

    public static final String MISSING_PREFIX = "MISSING_PREFIX";
    public static final String INVALID_PREFIX = "INVALID_PREFIX";
    public static final String UNSUPPORTED_RANKING = "UNSUPPORTED_RANKING";
    public static final String INVALID_LIMIT = "INVALID_LIMIT";

    private final String code;

    public SuggestionRequestException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String code() {
        return code;
    }

    public static SuggestionRequestException missingPrefix() {
        return new SuggestionRequestException(MISSING_PREFIX, "Query parameter q is required.");
    }

    public static SuggestionRequestException invalidPrefix(String message) {
        return new SuggestionRequestException(INVALID_PREFIX, message);
    }

    public static SuggestionRequestException unsupportedRanking() {
        return new SuggestionRequestException(
                UNSUPPORTED_RANKING,
                "Supported ranking modes are overall and trending.");
    }

    public static SuggestionRequestException invalidLimit(String message) {
        return new SuggestionRequestException(INVALID_LIMIT, message);
    }
}
