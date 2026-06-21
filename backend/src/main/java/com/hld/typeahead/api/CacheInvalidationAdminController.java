package com.hld.typeahead.api;

import com.hld.typeahead.cache.SuggestionCacheInvalidationListener;
import com.hld.typeahead.config.AppProperties;
import java.util.Locale;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CacheInvalidationAdminController {

    private final SuggestionCacheInvalidationListener invalidationListener;
    private final AppProperties appProperties;

    public CacheInvalidationAdminController(
            SuggestionCacheInvalidationListener invalidationListener,
            AppProperties appProperties
    ) {
        this.invalidationListener = invalidationListener;
        this.appProperties = appProperties;
    }

    @GetMapping("/admin/cache/invalidation/status")
    public CacheInvalidationStatusResponse status() {
        ensureDevelopmentOnlyEndpoint();
        return CacheInvalidationStatusResponse.from(invalidationListener.stats());
    }

    private void ensureDevelopmentOnlyEndpoint() {
        String environment = appProperties.environment().toLowerCase(Locale.ROOT);
        if (!"development".equals(environment) && !"local".equals(environment) && !"test".equals(environment)) {
            throw new DevelopmentOnlyEndpointException(
                    "Cache invalidation admin endpoints are available only in development.");
        }
    }
}
