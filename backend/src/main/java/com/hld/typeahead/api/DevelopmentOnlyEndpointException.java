package com.hld.typeahead.api;

public class DevelopmentOnlyEndpointException extends RuntimeException {

    public DevelopmentOnlyEndpointException(String message) {
        super(message);
    }
}
