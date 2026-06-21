package com.hld.typeahead.api;

import com.hld.typeahead.search.BatchFlushResult;
import com.hld.typeahead.search.BatchManualFlushException;
import com.hld.typeahead.search.BatchWriter;
import com.hld.typeahead.config.AppProperties;
import com.hld.typeahead.search.SearchRequestException;
import com.hld.typeahead.search.SearchResult;
import com.hld.typeahead.search.SearchService;
import java.util.Locale;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SearchController {

    private final SearchService searchService;
    private final BatchWriter batchWriter;
    private final AppProperties appProperties;

    public SearchController(SearchService searchService, BatchWriter batchWriter, AppProperties appProperties) {
        this.searchService = searchService;
        this.batchWriter = batchWriter;
        this.appProperties = appProperties;
    }

    @PostMapping("/search")
    public SearchResponse search(@RequestBody(required = false) SearchRequest request) {
        if (request == null) {
            throw SearchRequestException.invalidRequest("Search request body is required.");
        }

        SearchResult result = searchService.search(request.query());
        return new SearchResponse(result.message());
    }

    @PostMapping("/admin/batch/flush")
    public BatchFlushResponse flushBatch() {
        ensureDevelopmentOnlyEndpoint();
        BatchFlushResult result = batchWriter.flushNow();
        if (result.flushed() && !result.success()) {
            throw new BatchManualFlushException("Unable to flush the search batch.");
        }
        return BatchFlushResponse.from(result);
    }

    @GetMapping("/admin/batch/status")
    public BatchStatusResponse batchStatus() {
        ensureDevelopmentOnlyEndpoint();
        return BatchStatusResponse.from(batchWriter.stats());
    }

    private void ensureDevelopmentOnlyEndpoint() {
        String environment = appProperties.environment().toLowerCase(Locale.ROOT);
        if (!"development".equals(environment) && !"local".equals(environment) && !"test".equals(environment)) {
            throw new DevelopmentOnlyEndpointException("Batch admin endpoints are available only in development.");
        }
    }
}
