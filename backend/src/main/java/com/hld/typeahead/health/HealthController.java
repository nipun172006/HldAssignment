package com.hld.typeahead.health;

import com.hld.typeahead.config.AppProperties;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HealthController {

    private final AppProperties appProperties;

    public HealthController(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    @GetMapping("/health")
    public HealthResponse health() {
        return new HealthResponse(true, appProperties.name(), appProperties.environment());
    }
}
