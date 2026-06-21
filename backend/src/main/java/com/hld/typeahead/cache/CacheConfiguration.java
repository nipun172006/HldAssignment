package com.hld.typeahead.cache;

import com.hld.typeahead.config.AppProperties;
import java.time.Clock;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CacheConfiguration {

    private static final Logger log = LoggerFactory.getLogger(CacheConfiguration.class);

    @Bean(destroyMethod = "clear") // Optional: clearer naming. The nodes themselves need to be closed. We'll manage them via a list.
    public DistributedSuggestionCache distributedSuggestionCache(AppProperties appProperties, Clock clock, com.fasterxml.jackson.databind.ObjectMapper objectMapper, org.springframework.context.ApplicationContext context) {
        AppProperties.Cache cache = appProperties.cache();
        Duration ttl = Duration.ofSeconds(cache.ttlSeconds());
        
        ConsistentHashRing ring = new ConsistentHashRing(cache.virtualNodes());
        java.util.Map<String, SuggestionCacheNode> nodes = new java.util.LinkedHashMap<>();
        
        boolean isRedis = "redis".equalsIgnoreCase(cache.backend());
        
        for (int i = 1; i <= cache.nodeCount(); i++) {
            String nodeName = "redis-node-" + i;
            SuggestionCacheNode node;
            if (isRedis) {
                String uri = cache.uris() != null ? cache.uris().get(nodeName) : null;
                if (uri == null) {
                    throw new IllegalStateException("Missing Redis URI for node: " + nodeName);
                }
                io.lettuce.core.RedisClient redisClient = io.lettuce.core.RedisClient.create(uri);
                io.lettuce.core.api.StatefulRedisConnection<String, String> connection = redisClient.connect();
                // We wrap it so we can close client and connection
                node = new RedisSuggestionCacheNode(nodeName, connection, objectMapper, ttl) {
                    @Override
                    public void close() {
                        super.close();
                        redisClient.shutdown();
                    }
                };
            } else {
                nodeName = "cache-node-" + i;
                node = new InMemorySuggestionCacheNode(nodeName, cache.nodeCapacity(), ttl, clock);
            }
            nodes.put(nodeName, node);
            ring.addNode(nodeName);
        }
        
        DistributedSuggestionCache distributedCache = new DistributedSuggestionCache(
                ring,
                nodes,
                cache.nodeCapacity(),
                ttl,
                clock
        );
        
        log.info("Distributed logical suggestion cache ready: backend={}, nodes={}, capacityPerNode={}, ttl={}, virtualNodesPerNode={}",
                cache.backend(),
                cache.nodeCount(),
                cache.nodeCapacity(),
                ttl,
                cache.virtualNodes()
        );
        
        // Register shutdown hook for the nodes
        if (context instanceof org.springframework.context.ConfigurableApplicationContext) {
            ((org.springframework.context.ConfigurableApplicationContext) context).addApplicationListener(
                    event -> {
                        if (event instanceof org.springframework.context.event.ContextClosedEvent) {
                            nodes.values().forEach(n -> {
                                try {
                                    n.close();
                                } catch (Exception e) {
                                    log.error("Failed to close cache node", e);
                                }
                            });
                        }
                    }
            );
        }
        
        return distributedCache;
    }
}
