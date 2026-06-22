package com.hld.typeahead.cache;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.locks.ReentrantLock;

public class InMemorySuggestionCacheNode implements SuggestionCacheNode {

    private final String name;
    private final int capacity;
    private final Duration defaultTtl;
    private final Clock clock;
    private final ReentrantLock lock = new ReentrantLock();
    private final LinkedHashMap<String, CacheEntry<SuggestionCacheValue>> entries = new LinkedHashMap<>(16, 0.75f, true);

    private long hits;
    private long misses;
    private long evictions;
    private long expirations;
    private long sets;
    private long deletes;

    public InMemorySuggestionCacheNode(String name, int capacity, Duration defaultTtl, Clock clock) {
        this.name = requireNodeName(name);
        if (capacity <= 0) {
            throw new IllegalArgumentException("Cache node capacity must be positive.");
        }
        this.capacity = capacity;
        this.defaultTtl = requirePositiveTtl(defaultTtl);
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public CacheLookup<SuggestionCacheValue> get(String key) {
        String normalizedKey = requireKey(key);
        lock.lock();
        try {
            CacheEntry<SuggestionCacheValue> entry = entries.get(normalizedKey);
            if (entry == null) {
                misses++;
                return CacheLookup.miss(name);
            }

            Instant now = clock.instant();
            if (entry.isExpired(now)) {
                entries.remove(normalizedKey);
                expirations++;
                misses++;
                return CacheLookup.miss(name);
            }

            hits++;
            return CacheLookup.hit(name, entry.value(), remainingTtl(entry, now));
        } finally {
            lock.unlock();
        }
    }

    public void set(String key, SuggestionCacheValue value) {
        set(key, value, defaultTtl);
    }

    public void set(String key, SuggestionCacheValue value, Duration ttl) {
        String normalizedKey = requireKey(key);
        Objects.requireNonNull(value, "value");
        Duration effectiveTtl = requirePositiveTtl(ttl);
        Instant now = clock.instant();
        CacheEntry<SuggestionCacheValue> entry = new CacheEntry<>(value, now, now.plus(effectiveTtl));

        lock.lock();
        try {
            entries.put(normalizedKey, entry);
            sets++;
            if (entries.size() > capacity) {
                Iterator<Map.Entry<String, CacheEntry<SuggestionCacheValue>>> iterator = entries.entrySet().iterator();
                if (iterator.hasNext()) {
                    iterator.next();
                    iterator.remove();
                    evictions++;
                }
            }
        } finally {
            lock.unlock();
        }
    }

    public boolean delete(String key) {
        String normalizedKey = requireKey(key);
        lock.lock();
        try {
            boolean removed = entries.remove(normalizedKey) != null;
            if (removed) {
                deletes++;
            }
            return removed;
        } finally {
            lock.unlock();
        }
    }

    public CacheInspection<SuggestionCacheValue> inspect(String key) {
        String normalizedKey = requireKey(key);
        lock.lock();
        try {
            CacheEntry<SuggestionCacheValue> entry = findWithoutAccessOrderChange(normalizedKey);
            if (entry == null) {
                return CacheInspection.miss(name);
            }

            Instant now = clock.instant();
            if (entry.isExpired(now)) {
                entries.remove(normalizedKey);
                expirations++;
                return CacheInspection.expired(name);
            }

            return CacheInspection.hit(name, entry.value(), remainingTtl(entry, now));
        } finally {
            lock.unlock();
        }
    }

    public void clear() {
        lock.lock();
        try {
            entries.clear();
        } finally {
            lock.unlock();
        }
    }

    public CacheNodeStats stats() {
        lock.lock();
        try {
            removeExpiredEntries(clock.instant());
            return new CacheNodeStats(
                    name,
                    capacity,
                    entries.size(),
                    hits,
                    misses,
                    evictions,
                    expirations,
                    sets,
                    deletes,
                    0,
                    true
            );
        } finally {
            lock.unlock();
        }
    }

    public String name() {
        return name;
    }

    private CacheEntry<SuggestionCacheValue> findWithoutAccessOrderChange(String key) {
        for (Map.Entry<String, CacheEntry<SuggestionCacheValue>> entry : entries.entrySet()) {
            if (entry.getKey().equals(key)) {
                return entry.getValue();
            }
        }
        return null;
    }

    private void removeExpiredEntries(Instant now) {
        Iterator<Map.Entry<String, CacheEntry<SuggestionCacheValue>>> iterator = entries.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<String, CacheEntry<SuggestionCacheValue>> entry = iterator.next();
            if (entry.getValue().isExpired(now)) {
                iterator.remove();
                expirations++;
            }
        }
    }

    private Duration remainingTtl(CacheEntry<SuggestionCacheValue> entry, Instant now) {
        Duration remaining = Duration.between(now, entry.expiresAt());
        return remaining.isNegative() ? Duration.ZERO : remaining;
    }

    private String requireNodeName(String nodeName) {
        Objects.requireNonNull(nodeName, "nodeName");
        if (nodeName.isBlank()) {
            throw new IllegalArgumentException("Cache node name must not be blank.");
        }
        return nodeName;
    }

    private String requireKey(String key) {
        Objects.requireNonNull(key, "key");
        if (key.isBlank()) {
            throw new IllegalArgumentException("Cache key must not be blank.");
        }
        return key;
    }

    private Duration requirePositiveTtl(Duration ttl) {
        Objects.requireNonNull(ttl, "ttl");
        if (ttl.isZero() || ttl.isNegative()) {
            throw new IllegalArgumentException("Cache TTL must be positive.");
        }
        return ttl;
    }
}
