package com.hld.typeahead.suggestion;

import com.hld.typeahead.database.DatabaseConnectionFactory;
import com.hld.typeahead.database.SchemaInitializer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.time.Instant;
import java.util.List;

public final class RankingDemoCli {

    private RankingDemoCli() {
    }

    public static void main(String[] args) throws Exception {
        Path dbPath = Files.createTempFile("search-typeahead-ranking-demo-", ".db");
        DatabaseConnectionFactory factory = new DatabaseConnectionFactory(dbPath, 1000);
        new SchemaInitializer(factory).initialize();
        seed(factory);

        SuggestionRepository repository = new SuggestionRepository(factory);
        TrendingRanker ranker = new TrendingRanker();
        Instant windowStart = Instant.parse("2026-06-21T00:00:00Z");

        List<Suggestion> overall = repository.findOverallSuggestions("iphone", 10);
        List<TrendingSuggestion> trending = ranker.rank(
                repository.findHistoricalTrendingCandidates("iphone", windowStart, 50),
                repository.findRecentTrendingCandidates("iphone", windowStart, 50),
                3.0,
                10
        );

        System.out.println("Ranking demo database: " + dbPath);
        System.out.println("Overall ranking for prefix 'iphone':");
        for (int index = 0; index < overall.size(); index++) {
            Suggestion suggestion = overall.get(index);
            System.out.printf(
                    "%d. %s total=%d%n",
                    index + 1,
                    suggestion.query(),
                    suggestion.totalCount()
            );
        }

        System.out.println();
        System.out.println("Trending ranking for prefix 'iphone':");
        for (int index = 0; index < trending.size(); index++) {
            TrendingSuggestion suggestion = trending.get(index);
            System.out.printf(
                    "%d. %s total=%d recent=%d score=%.4f%n",
                    index + 1,
                    suggestion.query(),
                    suggestion.totalCount(),
                    suggestion.recentCount(),
                    suggestion.score()
            );
        }
    }

    private static void seed(DatabaseConnectionFactory factory) throws Exception {
        seedQuery(factory, "iphone classic", "iphone classic", 10_000);
        seedQuery(factory, "iphone viral", "iphone viral", 10);
        seedQuery(factory, "iphone steady", "iphone steady", 1_000);
        seedRecent(factory, "iphone viral", Instant.parse("2026-06-21T18:00:00Z"), 500);
        seedRecent(factory, "iphone steady", Instant.parse("2026-06-21T18:00:00Z"), 10);
        seedRecent(factory, "iphone classic", Instant.parse("2026-06-19T18:00:00Z"), 999);
    }

    private static void seedQuery(
            DatabaseConnectionFactory factory,
            String query,
            String normalizedQuery,
            long totalCount
    ) throws Exception {
        try (
                Connection connection = factory.openConnection();
                PreparedStatement statement = connection.prepareStatement("""
                        INSERT INTO queries(query, normalized_query, total_count, created_at, updated_at)
                        VALUES (?, ?, ?, '2026-01-01T00:00:00Z', '2026-01-01T00:00:00Z')
                        """)
        ) {
            statement.setString(1, query);
            statement.setString(2, normalizedQuery);
            statement.setLong(3, totalCount);
            statement.executeUpdate();
        }
    }

    private static void seedRecent(
            DatabaseConnectionFactory factory,
            String normalizedQuery,
            Instant bucketStart,
            long count
    ) throws Exception {
        try (
                Connection connection = factory.openConnection();
                PreparedStatement statement = connection.prepareStatement("""
                        INSERT INTO recent_query_counts(normalized_query, bucket_start, count)
                        VALUES (?, ?, ?)
                        """)
        ) {
            statement.setString(1, normalizedQuery);
            statement.setString(2, bucketStart.toString());
            statement.setLong(3, count);
            statement.executeUpdate();
        }
    }
}
