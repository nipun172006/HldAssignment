package com.hld.typeahead.cache;

public class CacheInternalException extends RuntimeException {

    public CacheInternalException(String message) {
        super(message);
    }

    public CacheInternalException(String message, Throwable cause) {
        super(message, cause);
    }
}
