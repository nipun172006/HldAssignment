package com.hld.typeahead.cache;

import java.time.Duration;

public interface SuggestionCacheNode extends AutoCloseable {

    String name();

    CacheLookup<SuggestionCacheValue> get(String key);

    void set(String key, SuggestionCacheValue value);

    void set(String key, SuggestionCacheValue value, Duration ttl);

    boolean delete(String key);

    CacheInspection<SuggestionCacheValue> inspect(String key);

    CacheNodeStats stats();

    void clear();

    @Override
    default void close() throws Exception {
        // Default no-op for nodes that don't require resource cleanup
    }
}
