package com.hld.typeahead.cache;

import com.hld.typeahead.search.BatchFlushListener;
import com.hld.typeahead.search.BatchPersistenceResult;
import java.time.Clock;
import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class SuggestionCacheInvalidationListener implements BatchFlushListener {

    private static final Logger log = LoggerFactory.getLogger(SuggestionCacheInvalidationListener.class);
    private static final String SANITIZED_FAILURE_MESSAGE =
            "Cache invalidation failed for one or more keys.";

    private final DistributedSuggestionCache suggestionCache;
    private final PrefixInvalidationKeyGenerator keyGenerator;
    private final Clock clock;
    private final AtomicLong successfulInvalidations = new AtomicLong();
    private final AtomicLong failedInvalidations = new AtomicLong();
    private final AtomicLong changedQueriesProcessed = new AtomicLong();
    private final AtomicLong uniqueCacheKeysExamined = new AtomicLong();
    private final AtomicLong cacheKeysWithEntriesRemoved = new AtomicLong();
    private final AtomicLong physicalEntriesRemoved = new AtomicLong();
    private final AtomicReference<Instant> lastSuccessfulInvalidationTime = new AtomicReference<>();
    private final AtomicReference<Instant> lastFailedInvalidationTime = new AtomicReference<>();
    private final AtomicReference<String> lastError = new AtomicReference<>();
    private final AtomicReference<CacheInvalidationResult> lastResult = new AtomicReference<>();

    public SuggestionCacheInvalidationListener(
            DistributedSuggestionCache suggestionCache,
            PrefixInvalidationKeyGenerator keyGenerator,
            Clock clock
    ) {
        this.suggestionCache = suggestionCache;
        this.keyGenerator = keyGenerator;
        this.clock = clock;
    }

    @Override
    public void afterSuccessfulFlush(BatchPersistenceResult result) {
        Objects.requireNonNull(result, "result");
        invalidateChangedQueries(result.changedNormalizedQueries());
    }

    public CacheInvalidationResult invalidateChangedQueries(Set<String> changedNormalizedQueries) {
        Objects.requireNonNull(changedNormalizedQueries, "changedNormalizedQueries");
        if (changedNormalizedQueries.isEmpty()) {
            CacheInvalidationResult result = new CacheInvalidationResult(
                    0,
                    0,
                    0,
                    Set.of(),
                    0,
                    0,
                    true,
                    null
            );
            lastResult.set(result);
            return result;
        }

        long startedNanos = System.nanoTime();
        Set<String> uniquePrefixes;
        Set<String> cacheKeys;
        try {
            uniquePrefixes = keyGenerator.uniquePrefixes(changedNormalizedQueries);
            LinkedHashSet<String> keys = new LinkedHashSet<>(
                    keyGenerator.cacheKeysForAllSuggestionRankings(changedNormalizedQueries)
            );
            keys.add(SuggestionCacheKey.globalTrending().value());
            cacheKeys = Collections.unmodifiableSet(keys);
        } catch (RuntimeException ex) {
            CacheInvalidationResult result = failedResult(
                    changedNormalizedQueries.size(),
                    0,
                    0,
                    Set.of(),
                    0,
                    startedNanos,
                    ex
            );
            record(result);
            log.warn(
                    "Suggestion cache invalidation failed before key deletion: changedQueries={}, message={}",
                    result.changedNormalizedQueryCount(),
                    result.failureMessage()
            );
            return result;
        }

        LinkedHashSet<String> removedKeys = new LinkedHashSet<>();
        long removedEntries = 0;
        String failureMessage = null;

        for (String cacheKey : cacheKeys) {
            try {
                DeleteEverywhereResult deleteResult = suggestionCache.deleteEverywhere(cacheKey);
                if (deleteResult.physicalEntriesRemoved() > 0) {
                    removedKeys.add(cacheKey);
                    removedEntries += deleteResult.physicalEntriesRemoved();
                }
            } catch (RuntimeException ex) {
                String sanitized = sanitize(ex);
                if (failureMessage == null) {
                    failureMessage = sanitized;
                }
                log.warn("Suggestion cache invalidation failed for one cache key: {}", sanitized);
            }
        }

        CacheInvalidationResult result = new CacheInvalidationResult(
                changedNormalizedQueries.size(),
                uniquePrefixes.size(),
                cacheKeys.size(),
                removedKeys,
                removedEntries,
                elapsedMilliseconds(startedNanos),
                failureMessage == null,
                failureMessage
        );
        record(result);
        log.info(
                "Suggestion cache invalidation completed: changedQueries={}, uniqueKeys={}, keysRemoved={}, "
                        + "physicalEntriesRemoved={}, success={}",
                result.changedNormalizedQueryCount(),
                result.uniqueCacheKeyCount(),
                result.cacheKeysWithEntriesRemovedCount(),
                result.physicalEntriesRemoved(),
                result.success()
        );
        return result;
    }

    public CacheInvalidationStats stats() {
        return new CacheInvalidationStats(
                successfulInvalidations.get(),
                failedInvalidations.get(),
                changedQueriesProcessed.get(),
                uniqueCacheKeysExamined.get(),
                cacheKeysWithEntriesRemoved.get(),
                physicalEntriesRemoved.get(),
                lastSuccessfulInvalidationTime.get(),
                lastFailedInvalidationTime.get(),
                lastError.get()
        );
    }

    public CacheInvalidationResult lastResult() {
        return lastResult.get();
    }

    private CacheInvalidationResult failedResult(
            int changedQueryCount,
            int uniquePrefixCount,
            int uniqueCacheKeyCount,
            Set<String> removedKeys,
            long removedEntries,
            long startedNanos,
            RuntimeException ex
    ) {
        return new CacheInvalidationResult(
                changedQueryCount,
                uniquePrefixCount,
                uniqueCacheKeyCount,
                removedKeys,
                removedEntries,
                elapsedMilliseconds(startedNanos),
                false,
                sanitize(ex)
        );
    }

    private void record(CacheInvalidationResult result) {
        changedQueriesProcessed.addAndGet(result.changedNormalizedQueryCount());
        uniqueCacheKeysExamined.addAndGet(result.uniqueCacheKeyCount());
        cacheKeysWithEntriesRemoved.addAndGet(result.cacheKeysWithEntriesRemovedCount());
        physicalEntriesRemoved.addAndGet(result.physicalEntriesRemoved());
        if (result.success()) {
            successfulInvalidations.incrementAndGet();
            lastSuccessfulInvalidationTime.set(clock.instant());
        } else {
            failedInvalidations.incrementAndGet();
            lastFailedInvalidationTime.set(clock.instant());
            lastError.set(result.failureMessage());
        }
        lastResult.set(result);
    }

    private long elapsedMilliseconds(long startedNanos) {
        return TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedNanos);
    }

    private String sanitize(RuntimeException ex) {
        return SANITIZED_FAILURE_MESSAGE;
    }
}
