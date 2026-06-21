package com.hld.typeahead.health;

public record HealthResponse(
        boolean ok,
        String service,
        String environment
) {
}
