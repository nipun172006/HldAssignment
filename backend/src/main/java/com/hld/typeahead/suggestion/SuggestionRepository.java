package com.hld.typeahead.suggestion;

import com.hld.typeahead.database.DatabaseConnectionFactory;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Repository;

@Repository
public class SuggestionRepository {

    static final int SAFE_MAX_LIMIT = 100;

    static final String FIND_OVERALL_WITH_UPPER_SQL = """
            SELECT
                query,
                normalized_query,
                total_count
            FROM queries
            WHERE normalized_query >= ?
              AND normalized_query < ?
            ORDER BY
                total_count DESC,
                normalized_query ASC
            LIMIT ?
            """;

    static final String FIND_OVERALL_WITHOUT_UPPER_SQL = """
            SELECT
                query,
                normalized_query,
                total_count
            FROM queries
            WHERE normalized_query >= ?
            ORDER BY
                total_count DESC,
                normalized_query ASC
            LIMIT ?
            """;

    static final String FIND_TRENDING_HISTORICAL_WITH_UPPER_SQL = """
            SELECT
                q.query,
                q.normalized_query,
                q.total_count,
                COALESCE((
                    SELECT SUM(r.count)
                    FROM recent_query_counts r
                    WHERE r.normalized_query = q.normalized_query
                      AND r.bucket_start >= ?
                ), 0) AS recent_count
            FROM queries q
            WHERE q.normalized_query >= ?
              AND q.normalized_query < ?
            ORDER BY
                q.total_count DESC,
                q.normalized_query ASC
            LIMIT ?
            """;

    static final String FIND_TRENDING_HISTORICAL_WITHOUT_UPPER_SQL = """
            SELECT
                q.query,
                q.normalized_query,
                q.total_count,
                COALESCE((
                    SELECT SUM(r.count)
                    FROM recent_query_counts r
                    WHERE r.normalized_query = q.normalized_query
                      AND r.bucket_start >= ?
                ), 0) AS recent_count
            FROM queries q
            WHERE q.normalized_query >= ?
            ORDER BY
                q.total_count DESC,
                q.normalized_query ASC
            LIMIT ?
            """;

    static final String FIND_TRENDING_RECENT_WITH_UPPER_SQL = """
            SELECT
                q.query,
                q.normalized_query,
                q.total_count,
                recent.recent_count
            FROM (
                SELECT normalized_query, SUM(count) AS recent_count
                FROM recent_query_counts
                WHERE bucket_start >= ?
                GROUP BY normalized_query
            ) recent
            JOIN queries q ON q.normalized_query = recent.normalized_query
            WHERE q.normalized_query >= ?
              AND q.normalized_query < ?
            ORDER BY
                recent.recent_count DESC,
                q.normalized_query ASC
            LIMIT ?
            """;

    static final String FIND_TRENDING_RECENT_WITHOUT_UPPER_SQL = """
            SELECT
                q.query,
                q.normalized_query,
                q.total_count,
                recent.recent_count
            FROM (
                SELECT normalized_query, SUM(count) AS recent_count
                FROM recent_query_counts
                WHERE bucket_start >= ?
                GROUP BY normalized_query
            ) recent
            JOIN queries q ON q.normalized_query = recent.normalized_query
            WHERE q.normalized_query >= ?
            ORDER BY
                recent.recent_count DESC,
                q.normalized_query ASC
            LIMIT ?
            """;

    static final String FIND_GLOBAL_HISTORICAL_SQL = """
            SELECT
                q.query,
                q.normalized_query,
                q.total_count,
                COALESCE((
                    SELECT SUM(r.count)
                    FROM recent_query_counts r
                    WHERE r.normalized_query = q.normalized_query
                      AND r.bucket_start >= ?
                ), 0) AS recent_count
            FROM queries q
            ORDER BY
                q.total_count DESC,
                q.normalized_query ASC
            LIMIT ?
            """;

    static final String FIND_GLOBAL_RECENT_SQL = """
            SELECT
                q.query,
                q.normalized_query,
                q.total_count,
                recent.recent_count
            FROM (
                SELECT normalized_query, SUM(count) AS recent_count
                FROM recent_query_counts
                WHERE bucket_start >= ?
                GROUP BY normalized_query
            ) recent
            JOIN queries q ON q.normalized_query = recent.normalized_query
            ORDER BY
                recent.recent_count DESC,
                q.normalized_query ASC
            LIMIT ?
            """;

    private final DatabaseConnectionFactory connectionFactory;

    public SuggestionRepository(DatabaseConnectionFactory connectionFactory) {
        this.connectionFactory = connectionFactory;
    }

    public List<Suggestion> findOverallSuggestions(String normalizedPrefix, int limit) {
        if (normalizedPrefix == null || normalizedPrefix.isEmpty()) {
            throw new IllegalArgumentException("Normalized prefix must not be empty.");
        }
        if (limit <= 0) {
            throw new IllegalArgumentException("Suggestion limit must be positive.");
        }

        int effectiveLimit = Math.min(limit, SAFE_MAX_LIMIT);
        PrefixRange range = PrefixRange.forPrefix(normalizedPrefix);

        try (Connection connection = connectionFactory.openConnection()) {
            if (range.upperExclusiveBound().isPresent()) {
                return queryWithUpperBound(connection, normalizedPrefix, range.upperExclusiveBound().get(), effectiveLimit);
            }
            return queryWithoutUpperBound(connection, normalizedPrefix, effectiveLimit);
        } catch (SQLException ex) {
            throw new SuggestionDataAccessException("Failed to read suggestions from the database.", ex);
        }
    }

    public List<TrendingSuggestion> findHistoricalTrendingCandidates(
            String normalizedPrefix,
            Instant windowStart,
            int limit
    ) {
        validatePrefixAndLimit(normalizedPrefix, limit);
        PrefixRange range = PrefixRange.forPrefix(normalizedPrefix);
        try (Connection connection = connectionFactory.openConnection()) {
            if (range.upperExclusiveBound().isPresent()) {
                try (PreparedStatement statement = connection.prepareStatement(FIND_TRENDING_HISTORICAL_WITH_UPPER_SQL)) {
                    statement.setString(1, windowStart.toString());
                    statement.setString(2, normalizedPrefix);
                    statement.setString(3, range.upperExclusiveBound().get());
                    statement.setInt(4, Math.min(limit, SAFE_MAX_LIMIT));
                    return readTrendingSuggestions(statement);
                }
            }
            try (PreparedStatement statement = connection.prepareStatement(FIND_TRENDING_HISTORICAL_WITHOUT_UPPER_SQL)) {
                statement.setString(1, windowStart.toString());
                statement.setString(2, normalizedPrefix);
                statement.setInt(3, Math.min(limit, SAFE_MAX_LIMIT));
                return readTrendingSuggestions(statement);
            }
        } catch (SQLException ex) {
            throw new SuggestionDataAccessException("Failed to read trending suggestions from the database.", ex);
        }
    }

    public List<TrendingSuggestion> findRecentTrendingCandidates(
            String normalizedPrefix,
            Instant windowStart,
            int limit
    ) {
        validatePrefixAndLimit(normalizedPrefix, limit);
        PrefixRange range = PrefixRange.forPrefix(normalizedPrefix);
        try (Connection connection = connectionFactory.openConnection()) {
            if (range.upperExclusiveBound().isPresent()) {
                try (PreparedStatement statement = connection.prepareStatement(FIND_TRENDING_RECENT_WITH_UPPER_SQL)) {
                    statement.setString(1, windowStart.toString());
                    statement.setString(2, normalizedPrefix);
                    statement.setString(3, range.upperExclusiveBound().get());
                    statement.setInt(4, Math.min(limit, SAFE_MAX_LIMIT));
                    return readTrendingSuggestions(statement);
                }
            }
            try (PreparedStatement statement = connection.prepareStatement(FIND_TRENDING_RECENT_WITHOUT_UPPER_SQL)) {
                statement.setString(1, windowStart.toString());
                statement.setString(2, normalizedPrefix);
                statement.setInt(3, Math.min(limit, SAFE_MAX_LIMIT));
                return readTrendingSuggestions(statement);
            }
        } catch (SQLException ex) {
            throw new SuggestionDataAccessException("Failed to read trending suggestions from the database.", ex);
        }
    }

    public List<TrendingSuggestion> findGlobalHistoricalCandidates(Instant windowStart, int limit) {
        validateLimit(limit);
        try (
                Connection connection = connectionFactory.openConnection();
                PreparedStatement statement = connection.prepareStatement(FIND_GLOBAL_HISTORICAL_SQL)
        ) {
            statement.setString(1, windowStart.toString());
            statement.setInt(2, Math.min(limit, SAFE_MAX_LIMIT));
            return readTrendingSuggestions(statement);
        } catch (SQLException ex) {
            throw new SuggestionDataAccessException("Failed to read global trending suggestions.", ex);
        }
    }

    public List<TrendingSuggestion> findGlobalRecentCandidates(Instant windowStart, int limit) {
        validateLimit(limit);
        try (
                Connection connection = connectionFactory.openConnection();
                PreparedStatement statement = connection.prepareStatement(FIND_GLOBAL_RECENT_SQL)
        ) {
            statement.setString(1, windowStart.toString());
            statement.setInt(2, Math.min(limit, SAFE_MAX_LIMIT));
            return readTrendingSuggestions(statement);
        } catch (SQLException ex) {
            throw new SuggestionDataAccessException("Failed to read global trending suggestions.", ex);
        }
    }

    private List<Suggestion> queryWithUpperBound(
            Connection connection,
            String normalizedPrefix,
            String upperExclusiveBound,
            int limit
    ) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(FIND_OVERALL_WITH_UPPER_SQL)) {
            statement.setString(1, normalizedPrefix);
            statement.setString(2, upperExclusiveBound);
            statement.setInt(3, limit);
            return readSuggestions(statement, normalizedPrefix);
        }
    }

    private List<Suggestion> queryWithoutUpperBound(Connection connection, String normalizedPrefix, int limit)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(FIND_OVERALL_WITHOUT_UPPER_SQL)) {
            statement.setString(1, normalizedPrefix);
            statement.setInt(2, limit);
            return readSuggestions(statement, normalizedPrefix);
        }
    }

    private List<Suggestion> readSuggestions(PreparedStatement statement, String normalizedPrefix)
            throws SQLException {
        List<Suggestion> suggestions = new ArrayList<>();
        try (ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                String normalizedQuery = resultSet.getString("normalized_query");
                if (normalizedQuery.startsWith(normalizedPrefix)) {
                    suggestions.add(new Suggestion(
                            resultSet.getString("query"),
                            normalizedQuery,
                            resultSet.getLong("total_count")
                    ));
                }
            }
        }
        return List.copyOf(suggestions);
    }

    private List<TrendingSuggestion> readTrendingSuggestions(PreparedStatement statement)
            throws SQLException {
        List<TrendingSuggestion> suggestions = new ArrayList<>();
        try (ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                suggestions.add(new TrendingSuggestion(
                        resultSet.getString("query"),
                        resultSet.getString("normalized_query"),
                        resultSet.getLong("total_count"),
                        resultSet.getLong("recent_count"),
                        0.0
                ));
            }
        }
        return List.copyOf(suggestions);
    }

    private void validatePrefixAndLimit(String normalizedPrefix, int limit) {
        if (normalizedPrefix == null || normalizedPrefix.isEmpty()) {
            throw new IllegalArgumentException("Normalized prefix must not be empty.");
        }
        validateLimit(limit);
    }

    private void validateLimit(int limit) {
        if (limit <= 0) {
            throw new IllegalArgumentException("Suggestion limit must be positive.");
        }
    }
}
