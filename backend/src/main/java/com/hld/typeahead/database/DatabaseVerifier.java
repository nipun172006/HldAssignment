package com.hld.typeahead.database;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class DatabaseVerifier {

    private static final List<String> REQUIRED_TABLES = List.of("queries", "recent_query_counts");
    private static final List<String> REQUIRED_INDEXES = List.of(
            "idx_queries_normalized_query",
            "idx_recent_query_counts_normalized_query",
            "idx_recent_query_counts_bucket_start"
    );
    private static final List<String> SAMPLE_PREFIXES = List.of("iph", "java", "machine", "data", "lap");

    private final DatabaseConnectionFactory connectionFactory;

    public DatabaseVerifier(DatabaseConnectionFactory connectionFactory) {
        this.connectionFactory = connectionFactory;
    }

    public DatabaseVerificationResult verify() {
        Path databasePath = connectionFactory.resolvedDatabasePath();
        boolean fileExists = Files.exists(databasePath);

        if (!fileExists) {
            return new DatabaseVerificationResult(
                    databasePath,
                    false,
                    0,
                    0,
                    0,
                    0,
                    emptyPresenceMap(REQUIRED_TABLES),
                    emptyPresenceMap(REQUIRED_INDEXES),
                    "unknown",
                    "not checked",
                    Map.of()
            );
        }

        try (Connection connection = connectionFactory.openConnection()) {
            return new DatabaseVerificationResult(
                    databasePath,
                    true,
                    scalarLong(connection, "SELECT COUNT(*) FROM queries"),
                    scalarLong(connection, "SELECT COALESCE(MIN(total_count), 0) FROM queries"),
                    scalarLong(connection, "SELECT COALESCE(MAX(total_count), 0) FROM queries"),
                    scalarLong(connection, "SELECT COUNT(*) FROM recent_query_counts"),
                    detectObjects(connection, "table", REQUIRED_TABLES),
                    detectObjects(connection, "index", REQUIRED_INDEXES),
                    pragmaString(connection, "journal_mode"),
                    pragmaString(connection, "integrity_check"),
                    samplePrefixes(connection)
            );
        } catch (SQLException ex) {
            throw new DatabaseVerificationException("Failed to verify database.", ex);
        }
    }

    private Map<String, Boolean> emptyPresenceMap(List<String> names) {
        Map<String, Boolean> result = new LinkedHashMap<>();
        for (String name : names) {
            result.put(name, false);
        }
        return result;
    }

    private Map<String, Boolean> detectObjects(Connection connection, String type, List<String> names)
            throws SQLException {
        Map<String, Boolean> result = new LinkedHashMap<>();
        String sql = "SELECT COUNT(*) FROM sqlite_master WHERE type = ? AND name = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (String name : names) {
                statement.setString(1, type);
                statement.setString(2, name);
                try (ResultSet resultSet = statement.executeQuery()) {
                    result.put(name, resultSet.next() && resultSet.getLong(1) > 0);
                }
            }
        }
        return result;
    }

    private long scalarLong(Connection connection, String sql) throws SQLException {
        try (
                Statement statement = connection.createStatement();
                ResultSet resultSet = statement.executeQuery(sql)
        ) {
            return resultSet.next() ? resultSet.getLong(1) : 0;
        }
    }

    private String pragmaString(Connection connection, String pragma) throws SQLException {
        try (
                Statement statement = connection.createStatement();
                ResultSet resultSet = statement.executeQuery("PRAGMA " + pragma)
        ) {
            return resultSet.next() ? resultSet.getString(1) : "unknown";
        }
    }

    private Map<String, List<DatabaseVerificationResult.SampleRow>> samplePrefixes(Connection connection)
            throws SQLException {
        Map<String, List<DatabaseVerificationResult.SampleRow>> result = new LinkedHashMap<>();
        String sql = """
                SELECT query, normalized_query, total_count
                FROM queries
                WHERE normalized_query LIKE ?
                ORDER BY total_count DESC, normalized_query ASC
                LIMIT 5
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (String prefix : SAMPLE_PREFIXES) {
                statement.setString(1, prefix + "%");
                List<DatabaseVerificationResult.SampleRow> rows = new ArrayList<>();
                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        rows.add(new DatabaseVerificationResult.SampleRow(
                                resultSet.getString("query"),
                                resultSet.getString("normalized_query"),
                                resultSet.getLong("total_count")
                        ));
                    }
                }
                result.put(prefix, rows);
            }
        }

        return result;
    }
}
