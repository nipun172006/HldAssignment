package com.hld.typeahead.cache;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.lettuce.core.SetArgs;
import io.lettuce.core.api.StatefulRedisConnection;
import io.lettuce.core.api.sync.RedisCommands;
import java.time.Duration;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class RedisSuggestionCacheNode implements SuggestionCacheNode {

    private static final Logger log = LoggerFactory.getLogger(RedisSuggestionCacheNode.class);

    private final String name;
    private final StatefulRedisConnection<String, String> connection;
    private final ObjectMapper objectMapper;
    private final Duration defaultTtl;

    private long hits;
    private long misses;
    private long sets;
    private long deletes;
    private long errors;

    public RedisSuggestionCacheNode(
            String name,
            StatefulRedisConnection<String, String> connection,
            ObjectMapper objectMapper,
            Duration defaultTtl
    ) {
        this.name = requireNodeName(name);
        this.connection = Objects.requireNonNull(connection, "connection");
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper");
        this.defaultTtl = requirePositiveTtl(defaultTtl);
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public CacheLookup<SuggestionCacheValue> get(String key) {
        String normalizedKey = requireKey(key);
        try {
            RedisCommands<String, String> commands = connection.sync();
            String json = commands.get(normalizedKey);
            if (json == null) {
                misses++;
                return CacheLookup.miss(name);
            }

            try {
                SuggestionCacheValue value = objectMapper.readValue(json, SuggestionCacheValue.class);
                hits++;
                long ttlSeconds = commands.ttl(normalizedKey);
                Duration remaining = ttlSeconds > 0 ? Duration.ofSeconds(ttlSeconds) : Duration.ZERO;
                return CacheLookup.hit(name, value, remaining);
            } catch (JsonProcessingException e) {
                log.warn("Cache node [{}] encountered malformed JSON for key [{}]. Deleting key.", name, normalizedKey, e);
                commands.del(normalizedKey);
                errors++;
                misses++;
                return CacheLookup.miss(name);
            }
        } catch (Exception e) {
            log.error("Cache node [{}] failed to get key [{}]", name, normalizedKey, e);
            errors++;
            misses++; // Fallback to miss
            return CacheLookup.miss(name);
        }
    }

    @Override
    public void set(String key, SuggestionCacheValue value) {
        set(key, value, defaultTtl);
    }

    @Override
    public void set(String key, SuggestionCacheValue value, Duration ttl) {
        String normalizedKey = requireKey(key);
        Objects.requireNonNull(value, "value");
        Duration effectiveTtl = requirePositiveTtl(ttl);
        try {
            String json = objectMapper.writeValueAsString(value);
            RedisCommands<String, String> commands = connection.sync();
            commands.set(normalizedKey, json, SetArgs.Builder.ex(effectiveTtl.getSeconds()));
            sets++;
        } catch (JsonProcessingException e) {
            log.error("Cache node [{}] failed to serialize value for key [{}]", name, normalizedKey, e);
            errors++;
        } catch (Exception e) {
            log.error("Cache node [{}] failed to set key [{}]", name, normalizedKey, e);
            errors++;
        }
    }

    @Override
    public boolean delete(String key) {
        String normalizedKey = requireKey(key);
        try {
            RedisCommands<String, String> commands = connection.sync();
            Long deleted = commands.del(normalizedKey);
            if (deleted != null && deleted > 0) {
                deletes++;
                return true;
            }
            return false;
        } catch (Exception e) {
            log.error("Cache node [{}] failed to delete key [{}]", name, normalizedKey, e);
            errors++;
            return false;
        }
    }

    @Override
    public CacheInspection<SuggestionCacheValue> inspect(String key) {
        String normalizedKey = requireKey(key);
        try {
            RedisCommands<String, String> commands = connection.sync();
            String json = commands.get(normalizedKey);
            if (json == null) {
                return CacheInspection.miss(name);
            }
            try {
                SuggestionCacheValue value = objectMapper.readValue(json, SuggestionCacheValue.class);
                long ttlSeconds = commands.ttl(normalizedKey);
                Duration remaining = ttlSeconds > 0 ? Duration.ofSeconds(ttlSeconds) : Duration.ZERO;
                return CacheInspection.hit(name, value, remaining);
            } catch (JsonProcessingException e) {
                return CacheInspection.miss(name); // Treat malformed as miss
            }
        } catch (Exception e) {
            log.error("Cache node [{}] failed to inspect key [{}]", name, normalizedKey, e);
            return CacheInspection.miss(name);
        }
    }

    @Override
    public CacheNodeStats stats() {
        long keyCount = 0;
        boolean connected = false;
        try {
            RedisCommands<String, String> commands = connection.sync();
            commands.ping();
            connected = true;
            Long dbSize = commands.dbsize();
            if (dbSize != null) {
                keyCount = dbSize;
            }
        } catch (Exception e) {
            log.error("Cache node [{}] failed to fetch stats", name, e);
            errors++;
        }
        return new CacheNodeStats(
                name,
                Integer.MAX_VALUE, // Redis capacity managed by allkeys-lru maxmemory
                (int) Math.min(keyCount, Integer.MAX_VALUE),
                hits,
                misses,
                0, // Evictions handled by Redis natively
                0, // Expirations handled by Redis natively
                sets,
                deletes,
                errors,
                connected
        );
    }

    @Override
    public void clear() {
        try {
            RedisCommands<String, String> commands = connection.sync();
            commands.flushdb();
        } catch (Exception e) {
            log.error("Cache node [{}] failed to clear", name, e);
        }
    }

    @Override
    public void close() {
        try {
            connection.close();
        } catch (Exception e) {
            log.warn("Cache node [{}] failed to close connection cleanly", name, e);
        }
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
