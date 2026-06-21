package com.hld.typeahead.cache;

import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Objects;
import java.util.TreeMap;
import java.util.concurrent.locks.ReentrantReadWriteLock;

public class ConsistentHashRing {

    private static final String SHA_256 = "SHA-256";

    private final int virtualNodeCount;
    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();
    private final NavigableMap<BigInteger, String> ring = new TreeMap<>();
    private final Map<String, List<BigInteger>> positionsByNode = new LinkedHashMap<>();

    public ConsistentHashRing(int virtualNodeCount) {
        if (virtualNodeCount <= 0) {
            throw new IllegalArgumentException("Virtual-node count must be positive.");
        }
        this.virtualNodeCount = virtualNodeCount;
    }

    public void addNode(String nodeName) {
        String normalizedNodeName = requireNodeName(nodeName);
        lock.writeLock().lock();
        List<BigInteger> positions = new ArrayList<>(virtualNodeCount);
        try {
            if (positionsByNode.containsKey(normalizedNodeName)) {
                return;
            }

            for (int index = 0; index < virtualNodeCount; index++) {
                BigInteger position = hashToPosition(normalizedNodeName + "#" + index);
                String existingNode = ring.get(position);
                if (existingNode != null) {
                    throw new CacheInternalException("Consistent hash ring position collision detected.");
                }
                ring.put(position, normalizedNodeName);
                positions.add(position);
            }
            positionsByNode.put(normalizedNodeName, List.copyOf(positions));
        } catch (RuntimeException ex) {
            positions.forEach(ring::remove);
            positionsByNode.remove(normalizedNodeName);
            throw ex;
        } finally {
            lock.writeLock().unlock();
        }
    }

    public void removeNode(String nodeName) {
        String normalizedNodeName = requireNodeName(nodeName);
        lock.writeLock().lock();
        try {
            List<BigInteger> positions = positionsByNode.remove(normalizedNodeName);
            if (positions == null) {
                return;
            }
            positions.forEach(ring::remove);
        } finally {
            lock.writeLock().unlock();
        }
    }

    public String getNodeName(String key) {
        return route(key).nodeName();
    }

    public HashRoute route(String key) {
        String normalizedKey = requireKey(key);
        lock.readLock().lock();
        try {
            if (ring.isEmpty()) {
                throw new CacheInternalException("Consistent hash ring has no cache nodes.");
            }

            BigInteger keyHash = hashToPosition(normalizedKey);
            Map.Entry<BigInteger, String> entry = ring.ceilingEntry(keyHash);
            if (entry == null) {
                entry = ring.firstEntry();
            }
            return new HashRoute(normalizedKey, keyHash, entry.getKey(), entry.getValue());
        } finally {
            lock.readLock().unlock();
        }
    }

    public List<String> listNodes() {
        lock.readLock().lock();
        try {
            return List.copyOf(positionsByNode.keySet());
        } finally {
            lock.readLock().unlock();
        }
    }

    public int physicalNodeCount() {
        lock.readLock().lock();
        try {
            return positionsByNode.size();
        } finally {
            lock.readLock().unlock();
        }
    }

    public int ringPositionCount() {
        lock.readLock().lock();
        try {
            return ring.size();
        } finally {
            lock.readLock().unlock();
        }
    }

    public static BigInteger hashToPosition(String value) {
        Objects.requireNonNull(value, "value");
        try {
            MessageDigest digest = MessageDigest.getInstance(SHA_256);
            return new BigInteger(1, digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new CacheInternalException("SHA-256 is not available for cache routing.", ex);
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
}
