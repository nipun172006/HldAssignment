package com.hld.typeahead.cache;

import java.time.Clock;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.locks.ReentrantReadWriteLock;

public class DistributedSuggestionCache implements AutoCloseable {

    private static final String NODE_PREFIX = "cache-node-";

    private final ConsistentHashRing ring;
    private final Map<String, SuggestionCacheNode> nodes;
    private final int nodeCapacity;
    private final Duration defaultTtl;
    private final Clock clock;
    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();

    public DistributedSuggestionCache(
            int nodeCount,
            int nodeCapacity,
            Duration defaultTtl,
            int virtualNodeCount,
            Clock clock
    ) {
        if (nodeCount < 2) {
            throw new IllegalArgumentException("Distributed cache node count must be at least two.");
        }
        this.ring = new ConsistentHashRing(virtualNodeCount);
        this.nodes = new LinkedHashMap<>();
        this.nodeCapacity = requirePositiveCapacity(nodeCapacity);
        this.defaultTtl = requirePositiveTtl(defaultTtl);
        this.clock = Objects.requireNonNull(clock, "clock");
        for (int index = 1; index <= nodeCount; index++) {
            addNode(NODE_PREFIX + index);
        }
    }

    public DistributedSuggestionCache(
            ConsistentHashRing ring,
            Map<String, SuggestionCacheNode> nodes,
            int nodeCapacity,
            Duration defaultTtl,
            Clock clock
    ) {
        this.ring = Objects.requireNonNull(ring, "ring");
        this.nodes = new LinkedHashMap<>(Objects.requireNonNull(nodes, "nodes"));
        this.nodeCapacity = requirePositiveCapacity(nodeCapacity);
        this.defaultTtl = requirePositiveTtl(defaultTtl);
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public CacheLookup<SuggestionCacheValue> get(String key) {
        String cacheKey = requireKey(key);
        lock.readLock().lock();
        try {
            SuggestionCacheNode node = routedNode(cacheKey);
            return node.get(cacheKey);
        } finally {
            lock.readLock().unlock();
        }
    }

    public void set(String key, SuggestionCacheValue value) {
        String cacheKey = requireKey(key);
        Objects.requireNonNull(value, "value");
        lock.readLock().lock();
        try {
            SuggestionCacheNode node = routedNode(cacheKey);
            node.set(cacheKey, value);
        } finally {
            lock.readLock().unlock();
        }
    }

    public boolean delete(String key) {
        String cacheKey = requireKey(key);
        lock.readLock().lock();
        try {
            SuggestionCacheNode node = routedNode(cacheKey);
            return node.delete(cacheKey);
        } finally {
            lock.readLock().unlock();
        }
    }

    public DeleteEverywhereResult deleteEverywhere(String key) {
        String cacheKey = requireKey(key);
        List<SuggestionCacheNode> nodeSnapshot;
        lock.readLock().lock();
        try {
            nodeSnapshot = List.copyOf(nodes.values());
        } finally {
            lock.readLock().unlock();
        }

        int removed = 0;
        for (SuggestionCacheNode node : nodeSnapshot) {
            if (node.delete(cacheKey)) {
                removed++;
            }
        }
        return new DeleteEverywhereResult(cacheKey, removed);
    }

    public CacheInspection<SuggestionCacheValue> inspect(String key) {
        String cacheKey = requireKey(key);
        lock.readLock().lock();
        try {
            SuggestionCacheNode node = routedNode(cacheKey);
            return node.inspect(cacheKey);
        } finally {
            lock.readLock().unlock();
        }
    }

    public String routeNode(String key) {
        return route(key).nodeName();
    }

    public HashRoute route(String key) {
        String cacheKey = requireKey(key);
        lock.readLock().lock();
        try {
            return ring.route(cacheKey);
        } finally {
            lock.readLock().unlock();
        }
    }

    public void addNode(String nodeName) {
        String normalizedNodeName = requireNodeName(nodeName);
        SuggestionCacheNode node = new InMemorySuggestionCacheNode(
                normalizedNodeName,
                nodeCapacity,
                defaultTtl,
                clock
        );
        addNode(node);
    }

    public void addNode(SuggestionCacheNode node) {
        Objects.requireNonNull(node, "node");
        String normalizedNodeName = node.name();
        lock.writeLock().lock();
        try {
            if (nodes.containsKey(normalizedNodeName)) {
                return;
            }

            nodes.put(normalizedNodeName, node);
            try {
                ring.addNode(normalizedNodeName);
            } catch (RuntimeException ex) {
                nodes.remove(normalizedNodeName);
                throw ex;
            }
        } finally {
            lock.writeLock().unlock();
        }
    }

    public void removeNode(String nodeName) {
        String normalizedNodeName = requireNodeName(nodeName);
        lock.writeLock().lock();
        try {
            ring.removeNode(normalizedNodeName);
            nodes.remove(normalizedNodeName);
        } finally {
            lock.writeLock().unlock();
        }
    }

    public DistributedCacheStats stats() {
        lock.readLock().lock();
        try {
            List<CacheNodeStats> stats = nodes.values().stream()
                    .map(SuggestionCacheNode::stats)
                    .toList();
            int keyCount = stats.stream().mapToInt(CacheNodeStats::keyCount).sum();
            long hits = stats.stream().mapToLong(CacheNodeStats::hits).sum();
            long misses = stats.stream().mapToLong(CacheNodeStats::misses).sum();
            long evictions = stats.stream().mapToLong(CacheNodeStats::evictions).sum();
            long expirations = stats.stream().mapToLong(CacheNodeStats::expirations).sum();
            long sets = stats.stream().mapToLong(CacheNodeStats::sets).sum();
            long deletes = stats.stream().mapToLong(CacheNodeStats::deletes).sum();
            long errors = stats.stream().mapToLong(CacheNodeStats::errors).sum();
            return new DistributedCacheStats(
                    ring.physicalNodeCount(),
                    ring.ringPositionCount(),
                    keyCount,
                    hits,
                    misses,
                    evictions,
                    expirations,
                    sets,
                    deletes,
                    errors,
                    stats
            );
        } finally {
            lock.readLock().unlock();
        }
    }

    public void clear() {
        lock.readLock().lock();
        try {
            nodes.values().forEach(SuggestionCacheNode::clear);
        } finally {
            lock.readLock().unlock();
        }
    }

    public List<String> listNodes() {
        lock.readLock().lock();
        try {
            return ring.listNodes();
        } finally {
            lock.readLock().unlock();
        }
    }

    @Override
    public void close() {
        List<SuggestionCacheNode> nodeSnapshot;
        lock.readLock().lock();
        try {
            nodeSnapshot = List.copyOf(nodes.values());
        } finally {
            lock.readLock().unlock();
        }

        for (SuggestionCacheNode node : nodeSnapshot) {
            try {
                node.close();
            } catch (Exception ex) {
                throw new CacheInternalException("Failed to close cache node " + node.name() + ".", ex);
            }
        }
    }

    void setOnNodeForTesting(String nodeName, String key, SuggestionCacheValue value) {
        String normalizedNodeName = requireNodeName(nodeName);
        String cacheKey = requireKey(key);
        Objects.requireNonNull(value, "value");
        SuggestionCacheNode node;
        lock.readLock().lock();
        try {
            node = nodes.get(normalizedNodeName);
        } finally {
            lock.readLock().unlock();
        }
        if (node == null) {
            throw new IllegalArgumentException("Cache node does not exist.");
        }
        node.set(cacheKey, value);
    }

    CacheInspection<SuggestionCacheValue> inspectOnNodeForTesting(String nodeName, String key) {
        String normalizedNodeName = requireNodeName(nodeName);
        String cacheKey = requireKey(key);
        SuggestionCacheNode node;
        lock.readLock().lock();
        try {
            node = nodes.get(normalizedNodeName);
        } finally {
            lock.readLock().unlock();
        }
        if (node == null) {
            throw new IllegalArgumentException("Cache node does not exist.");
        }
        return node.inspect(cacheKey);
    }

    List<CacheInspection<SuggestionCacheValue>> inspectEverywhereForTesting(String key) {
        String cacheKey = requireKey(key);
        List<SuggestionCacheNode> nodeSnapshot;
        lock.readLock().lock();
        try {
            nodeSnapshot = List.copyOf(nodes.values());
        } finally {
            lock.readLock().unlock();
        }
        return nodeSnapshot.stream()
                .map(node -> node.inspect(cacheKey))
                .toList();
    }

    private SuggestionCacheNode routedNode(String key) {
        String nodeName = ring.getNodeName(key);
        SuggestionCacheNode node = nodes.get(nodeName);
        if (node == null) {
            throw new CacheInternalException("Consistent hash ring routed to a missing cache node.");
        }
        return node;
    }

    private int requirePositiveCapacity(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("Cache node capacity must be positive.");
        }
        return capacity;
    }

    private Duration requirePositiveTtl(Duration ttl) {
        Objects.requireNonNull(ttl, "ttl");
        if (ttl.isZero() || ttl.isNegative()) {
            throw new IllegalArgumentException("Cache TTL must be positive.");
        }
        return ttl;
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
}
