package com.hld.typeahead.api;

import com.hld.typeahead.cache.CacheNodeStats;

public record CacheNodeStatsResponse(
        String node,
        int capacity,
        int keyCount,
        long hits,
        long misses,
        long evictions,
        long expirations,
        long sets,
        long deletes,
        long errors,
        boolean connected
) {

    public static CacheNodeStatsResponse from(CacheNodeStats stats) {
        return new CacheNodeStatsResponse(
                stats.nodeName(),
                stats.capacity(),
                stats.keyCount(),
                stats.hits(),
                stats.misses(),
                stats.evictions(),
                stats.expirations(),
                stats.sets(),
                stats.deletes(),
                stats.errors(),
                stats.connected()
        );
    }
}
