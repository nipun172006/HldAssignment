package com.hld.typeahead.search;

public class SearchRequestException extends RuntimeException {

    public static final String INVALID_SEARCH_REQUEST = "INVALID_SEARCH_REQUEST";
    public static final String INVALID_SEARCH_QUERY = "INVALID_SEARCH_QUERY";

    private final String code;

    public SearchRequestException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String code() {
        return code;
    }

    public static SearchRequestException invalidRequest(String message) {
        return new SearchRequestException(INVALID_SEARCH_REQUEST, message);
    }

    public static SearchRequestException invalidQuery(String message) {
        return new SearchRequestException(INVALID_SEARCH_QUERY, message);
    }
}
