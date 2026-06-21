package com.hld.typeahead.api;

import com.hld.typeahead.cache.DistributedSuggestionCache;
import com.hld.typeahead.cache.SuggestionCacheInvalidationListener;
import com.hld.typeahead.metrics.ApplicationMetricsService;
import com.hld.typeahead.search.BatchWriter;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class MetricsController {

    private final ApplicationMetricsService metricsService;
    private final DistributedSuggestionCache suggestionCache;
    private final BatchWriter batchWriter;
    private final SuggestionCacheInvalidationListener invalidationListener;
    private final com.hld.typeahead.config.AppProperties appProperties;

    public MetricsController(
            ApplicationMetricsService metricsService,
            DistributedSuggestionCache suggestionCache,
            BatchWriter batchWriter,
            SuggestionCacheInvalidationListener invalidationListener,
            com.hld.typeahead.config.AppProperties appProperties
    ) {
        this.metricsService = metricsService;
        this.suggestionCache = suggestionCache;
        this.batchWriter = batchWriter;
        this.invalidationListener = invalidationListener;
        this.appProperties = appProperties;
    }

    @GetMapping("/metrics")
    public MetricsResponse metrics() {
        return MetricsResponse.from(
                metricsService.snapshot(),
                suggestionCache.stats(),
                batchWriter.stats(),
                invalidationListener.stats(),
                appProperties.cache().backend()
        );
    }
}
