package com.hld.typeahead.search;

public enum FlushReason {
    MANUAL("manual"),
    SIZE("size"),
    INTERVAL("interval"),
    SHUTDOWN("shutdown");

    private final String apiValue;

    FlushReason(String apiValue) {
        this.apiValue = apiValue;
    }

    public String apiValue() {
        return apiValue;
    }
}
