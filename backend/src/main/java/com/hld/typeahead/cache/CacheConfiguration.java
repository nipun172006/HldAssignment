package com.hld.typeahead.cache;

import com.hld.typeahead.config.AppProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.lettuce.core.RedisClient;
import io.lettuce.core.RedisURI;
import io.lettuce.core.api.StatefulRedisConnection;
import java.time.Clock;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CacheConfiguration {

    private static final Logger log = LoggerFactory.getLogger(CacheConfiguration.class);

    @Bean(destroyMethod = "close")
    public DistributedSuggestionCache distributedSuggestionCache(
            AppProperties appProperties,
            Clock clock,
            ObjectMapper objectMapper
    ) {
        AppProperties.Cache cache = appProperties.cache();
        Duration ttl = Duration.ofSeconds(cache.ttlSeconds());

        ConsistentHashRing ring = new ConsistentHashRing(cache.virtualNodes());
        Map<String, SuggestionCacheNode> nodes = new LinkedHashMap<>();

        boolean isRedis = "redis".equalsIgnoreCase(cache.backend());
        if (isRedis && cache.nodeCount() != 3) {
            throw new IllegalStateException("Redis cache backend requires exactly three configured nodes.");
        }

        for (int i = 1; i <= cache.nodeCount(); i++) {
            String nodeName = "redis-node-" + i;
            SuggestionCacheNode node;
            if (isRedis) {
                String uri = cache.uris() != null ? cache.uris().get(nodeName) : null;
                if (uri == null) {
                    throw new IllegalStateException("Missing Redis URI for node: " + nodeName);
                }
                RedisURI redisUri = RedisURI.create(uri);
                redisUri.setTimeout(Duration.ofSeconds(2));
                RedisClient redisClient = RedisClient.create(redisUri);
                StatefulRedisConnection<String, String> connection = redisClient.connect();
                connection.sync().ping();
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

        return distributedCache;
    }
}
