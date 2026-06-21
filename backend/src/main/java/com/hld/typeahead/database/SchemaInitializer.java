package com.hld.typeahead.database;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import org.springframework.stereotype.Component;

@Component
public class SchemaInitializer {

    private final DatabaseConnectionFactory connectionFactory;

    public SchemaInitializer(DatabaseConnectionFactory connectionFactory) {
        this.connectionFactory = connectionFactory;
    }

    public void initialize() {
        try (Connection connection = connectionFactory.openConnection()) {
            boolean originalAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try (Statement statement = connection.createStatement()) {
                createSchema(statement);
                connection.commit();
            } catch (SQLException ex) {
                connection.rollback();
                throw new DatabaseInitializationException("Failed to initialize database schema.", ex);
            } finally {
                connection.setAutoCommit(originalAutoCommit);
            }
        } catch (SQLException ex) {
            throw new DatabaseInitializationException("Failed to open database for schema initialization.", ex);
        }
    }

    private void createSchema(Statement statement) throws SQLException {
        statement.execute("""
                CREATE TABLE IF NOT EXISTS queries (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    query TEXT NOT NULL,
                    normalized_query TEXT NOT NULL UNIQUE,
                    total_count INTEGER NOT NULL DEFAULT 0 CHECK (total_count >= 0),
                    created_at TEXT NOT NULL,
                    updated_at TEXT NOT NULL
                )
                """);

        statement.execute("""
                CREATE INDEX IF NOT EXISTS idx_queries_normalized_query
                ON queries(normalized_query)
                """);

        statement.execute("""
                CREATE TABLE IF NOT EXISTS recent_query_counts (
                    normalized_query TEXT NOT NULL,
                    bucket_start TEXT NOT NULL,
                    count INTEGER NOT NULL DEFAULT 0 CHECK (count >= 0),
                    PRIMARY KEY (normalized_query, bucket_start)
                )
                """);

        statement.execute("""
                CREATE INDEX IF NOT EXISTS idx_recent_query_counts_normalized_query
                ON recent_query_counts(normalized_query)
                """);

        statement.execute("""
                CREATE INDEX IF NOT EXISTS idx_recent_query_counts_bucket_start
                ON recent_query_counts(bucket_start)
                """);
    }
}
