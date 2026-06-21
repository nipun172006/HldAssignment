package com.hld.typeahead.search;

import com.hld.typeahead.normalization.NormalizedQuery;
import com.hld.typeahead.normalization.QueryNormalizer;
import com.hld.typeahead.normalization.QueryValidationException;
import org.springframework.stereotype.Service;

@Service
public class SearchService {

    public static final String SEARCHED_MESSAGE = "Searched";

    private final QueryNormalizer queryNormalizer;
    private final BatchWriter batchWriter;

    public SearchService(QueryNormalizer queryNormalizer, BatchWriter batchWriter) {
        this.queryNormalizer = queryNormalizer;
        this.batchWriter = batchWriter;
    }

    public SearchResult search(String rawQuery) {
        if (rawQuery == null) {
            throw SearchRequestException.invalidQuery("Search query is required.");
        }

        NormalizedQuery normalizedQuery = normalize(rawQuery);
        batchWriter.accept(normalizedQuery);
        return new SearchResult(SEARCHED_MESSAGE);
    }

    private NormalizedQuery normalize(String rawQuery) {
        try {
            return queryNormalizer.normalize(rawQuery);
        } catch (QueryValidationException ex) {
            throw SearchRequestException.invalidQuery(searchMessage(ex));
        }
    }

    private String searchMessage(QueryValidationException ex) {
        String message = ex.getMessage();
        if (message == null || message.isBlank()) {
            return "Search query is invalid.";
        }
        return message.replace("Query", "Search query").replace("query", "search query");
    }
}
