package com.hld.typeahead.cache;

import java.math.BigInteger;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ConsistentHashDemoCli {

    private static final int KEY_COUNT = 10_000;
    private static final int VIRTUAL_NODES = 100;

    private ConsistentHashDemoCli() {
    }

    public static void main(String[] args) {
        List<String> keys = deterministicKeys(KEY_COUNT);
        ConsistentHashRing threeNodeRing = ring("cache-node-1", "cache-node-2", "cache-node-3");
        Map<String, String> before = routes(threeNodeRing, keys);
        Map<String, Long> beforeDistribution = distribution(before);

        ConsistentHashRing fourNodeRing = ring("cache-node-1", "cache-node-2", "cache-node-3", "cache-node-4");
        Map<String, String> afterAdd = routes(fourNodeRing, keys);
        Map<String, Long> afterAddDistribution = distribution(afterAdd);
        double consistentAddRemap = remapPercent(before, afterAdd);

        Map<String, String> moduloThree = moduloRoutes(keys, 3);
        Map<String, String> moduloFour = moduloRoutes(keys, 4);
        double moduloRemap = remapPercent(moduloThree, moduloFour);

        ConsistentHashRing removedRing = ring("cache-node-1", "cache-node-3", "cache-node-4");
        Map<String, String> afterRemove = routes(removedRing, keys);
        Map<String, Long> afterRemoveDistribution = distribution(afterRemove);
        double removeRemap = remapPercent(afterAdd, afterRemove);

        System.out.println("Deterministic keys: " + KEY_COUNT);
        System.out.println("Virtual nodes per logical node: " + VIRTUAL_NODES);
        System.out.println("Three-node distribution: " + beforeDistribution);
        System.out.println("After adding cache-node-4 distribution: " + afterAddDistribution);
        System.out.printf("Consistent-hashing remapping after add: %.2f%%%n", consistentAddRemap);
        System.out.printf("Naive modulo remapping after 3 -> 4 nodes: %.2f%%%n", moduloRemap);
        if (consistentAddRemap < moduloRemap) {
            System.out.println("Consistent hashing remapped fewer keys than modulo hashing");
        } else {
            System.out.println("Consistent hashing did not remap fewer keys than modulo hashing in this run");
        }
        System.out.println("After removing cache-node-2 distribution: " + afterRemoveDistribution);
        System.out.printf("Consistent-hashing remapping after removal: %.2f%%%n", removeRemap);
    }

    private static ConsistentHashRing ring(String... nodeNames) {
        ConsistentHashRing ring = new ConsistentHashRing(VIRTUAL_NODES);
        for (String nodeName : nodeNames) {
            ring.addNode(nodeName);
        }
        return ring;
    }

    private static List<String> deterministicKeys(int count) {
        return java.util.stream.IntStream.range(0, count)
                .mapToObj(index -> "suggest:overall:demo-key-" + index)
                .toList();
    }

    private static Map<String, String> routes(ConsistentHashRing ring, List<String> keys) {
        Map<String, String> routes = new LinkedHashMap<>();
        for (String key : keys) {
            routes.put(key, ring.getNodeName(key));
        }
        return routes;
    }

    private static Map<String, String> moduloRoutes(List<String> keys, int nodeCount) {
        Map<String, String> routes = new LinkedHashMap<>();
        BigInteger divisor = BigInteger.valueOf(nodeCount);
        for (String key : keys) {
            int index = ConsistentHashRing.hashToPosition(key).mod(divisor).intValue() + 1;
            routes.put(key, "cache-node-" + index);
        }
        return routes;
    }

    private static Map<String, Long> distribution(Map<String, String> routes) {
        Map<String, Long> distribution = new LinkedHashMap<>();
        for (String nodeName : routes.values()) {
            distribution.merge(nodeName, 1L, Long::sum);
        }
        return distribution;
    }

    private static double remapPercent(Map<String, String> before, Map<String, String> after) {
        long remapped = before.entrySet().stream()
                .filter(entry -> !entry.getValue().equals(after.get(entry.getKey())))
                .count();
        return (remapped * 100.0) / before.size();
    }
}
