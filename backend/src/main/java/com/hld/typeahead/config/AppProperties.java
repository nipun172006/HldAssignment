package com.hld.typeahead.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app")
public record AppProperties(
        @NotBlank String name,
        @NotBlank String environment,
        @NotBlank String frontendOrigin,
        @NotBlank String databasePath,
        @Positive int queryMaxLength,
        @Valid Database database,
        @Valid Cache cache,
        @Valid Batch batch,
        @Valid Trending trending,
        @Valid Metrics metrics
) {

    public record Database(
            @PositiveOrZero int busyTimeoutMs
    ) {
    }

    public record Cache(
            @NotBlank String backend,
            java.util.Map<String, String> uris,
            @Min(2) int nodeCount,
            @Min(1) int ttlSeconds,
            @Min(1) int nodeCapacity,
            @Min(1) int virtualNodes
    ) {
    }

    public record Batch(
            boolean enabled,
            @Min(1) int flushIntervalSeconds,
            @Min(1) int size
    ) {
    }

    public record Trending(
            @Min(1) int windowHours,
            double recencyWeight,
            @Min(1) int candidateLimit
    ) {
    }

    public record Metrics(
            @Min(1) int latencySampleLimit
    ) {
    }
}
