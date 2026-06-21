package com.hld.typeahead.api;

import com.hld.typeahead.cache.CacheInternalException;
import com.hld.typeahead.normalization.QueryValidationException;
import com.hld.typeahead.search.BatchManualFlushException;
import com.hld.typeahead.search.SearchPersistenceException;
import com.hld.typeahead.search.SearchRequestException;
import com.hld.typeahead.suggestion.SuggestionDataAccessException;
import com.hld.typeahead.suggestion.SuggestionRequestException;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiErrorResponse> handleMissingParameter(
            MissingServletRequestParameterException ex,
            HttpServletRequest request
    ) {
        if ("q".equals(ex.getParameterName())) {
            return error(
                    HttpStatus.BAD_REQUEST,
                    SuggestionRequestException.MISSING_PREFIX,
                    "Query parameter q is required.",
                    request
            );
        }
        return error(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", "A required query parameter is missing.", request);
    }

    @ExceptionHandler(SuggestionRequestException.class)
    public ResponseEntity<ApiErrorResponse> handleSuggestionRequest(
            SuggestionRequestException ex,
            HttpServletRequest request
    ) {
        return error(HttpStatus.BAD_REQUEST, ex.code(), ex.getMessage(), request);
    }

    @ExceptionHandler(SearchRequestException.class)
    public ResponseEntity<ApiErrorResponse> handleSearchRequest(
            SearchRequestException ex,
            HttpServletRequest request
    ) {
        return error(HttpStatus.BAD_REQUEST, ex.code(), ex.getMessage(), request);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorResponse> handleUnreadableBody(
            HttpMessageNotReadableException ex,
            HttpServletRequest request
    ) {
        return error(
                HttpStatus.BAD_REQUEST,
                SearchRequestException.INVALID_SEARCH_REQUEST,
                "Search request body must be valid JSON.",
                request
        );
    }

    @ExceptionHandler(QueryValidationException.class)
    public ResponseEntity<ApiErrorResponse> handleQueryValidation(
            QueryValidationException ex,
            HttpServletRequest request
    ) {
        return error(HttpStatus.BAD_REQUEST, SuggestionRequestException.INVALID_PREFIX, "Prefix is invalid.", request);
    }

    @ExceptionHandler(SuggestionDataAccessException.class)
    public ResponseEntity<ApiErrorResponse> handleSuggestionDataAccess(
            SuggestionDataAccessException ex,
            HttpServletRequest request
    ) {
        log.error("Suggestion database access failed.", ex);
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "DATABASE_ERROR", "Unable to read suggestions.", request);
    }

    @ExceptionHandler(CacheInternalException.class)
    public ResponseEntity<ApiErrorResponse> handleCacheInternal(
            CacheInternalException ex,
            HttpServletRequest request
    ) {
        log.error("Suggestion cache failed.", ex);
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "CACHE_ERROR", "Unable to read suggestion cache.", request);
    }

    @ExceptionHandler(SearchPersistenceException.class)
    public ResponseEntity<ApiErrorResponse> handleSearchPersistence(
            SearchPersistenceException ex,
            HttpServletRequest request
    ) {
        log.error("Search batch database access failed.", ex);
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "DATABASE_ERROR", "Unable to persist search batch.", request);
    }

    @ExceptionHandler(BatchManualFlushException.class)
    public ResponseEntity<ApiErrorResponse> handleBatchManualFlush(
            BatchManualFlushException ex,
            HttpServletRequest request
    ) {
        log.error("Manual search batch flush failed.", ex);
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "BATCH_FLUSH_FAILED", "Unable to flush the search batch.", request);
    }

    @ExceptionHandler(DevelopmentOnlyEndpointException.class)
    public ResponseEntity<ApiErrorResponse> handleDevelopmentOnlyEndpoint(
            DevelopmentOnlyEndpointException ex,
            HttpServletRequest request
    ) {
        return error(HttpStatus.NOT_FOUND, "NOT_FOUND", "Route not found.", request);
    }

    @ExceptionHandler({NoHandlerFoundException.class, NoResourceFoundException.class})
    public ResponseEntity<ApiErrorResponse> handleNotFound(Exception ex, HttpServletRequest request) {
        return error(HttpStatus.NOT_FOUND, "NOT_FOUND", "Route not found.", request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleUnexpected(Exception ex, HttpServletRequest request) {
        log.error("Unexpected API error.", ex);
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "Unexpected server error.", request);
    }

    private ResponseEntity<ApiErrorResponse> error(
            HttpStatus status,
            String code,
            String message,
            HttpServletRequest request
    ) {
        return ResponseEntity.status(status).body(new ApiErrorResponse(
                code,
                message,
                request.getRequestURI(),
                Instant.now()
        ));
    }
}
