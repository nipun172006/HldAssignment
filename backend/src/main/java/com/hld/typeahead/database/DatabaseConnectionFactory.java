package com.hld.typeahead.database;

import com.hld.typeahead.config.AppProperties;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class DatabaseConnectionFactory {

    private final Path resolvedDatabasePath;
    private final int busyTimeoutMs;

    @Autowired
    public DatabaseConnectionFactory(AppProperties appProperties) {
        this(Path.of(appProperties.databasePath()), appProperties.database().busyTimeoutMs());
    }

    public DatabaseConnectionFactory(Path databasePath, int busyTimeoutMs) {
        if (busyTimeoutMs < 0) {
            throw new IllegalArgumentException("Database busy timeout must be non-negative.");
        }
        this.resolvedDatabasePath = databasePath.toAbsolutePath().normalize();
        this.busyTimeoutMs = busyTimeoutMs;
    }

    public Connection openConnection() throws SQLException {
        createParentDirectory();

        Connection connection = DriverManager.getConnection("jdbc:sqlite:" + resolvedDatabasePath);
        try {
            configureConnection(connection);
            return connection;
        } catch (SQLException | RuntimeException ex) {
            try {
                connection.close();
            } catch (SQLException closeEx) {
                ex.addSuppressed(closeEx);
            }
            throw ex;
        }
    }

    public Path resolvedDatabasePath() {
        return resolvedDatabasePath;
    }

    private void createParentDirectory() {
        Path parent = resolvedDatabasePath.getParent();
        if (parent == null) {
            return;
        }

        try {
            Files.createDirectories(parent);
        } catch (IOException ex) {
            throw new DatabaseInitializationException(
                    "Failed to create database directory " + parent + ".", ex);
        }
    }

    private void configureConnection(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON");
            statement.execute("PRAGMA busy_timeout = " + busyTimeoutMs);
            statement.execute("PRAGMA journal_mode = WAL");
            statement.execute("PRAGMA synchronous = NORMAL");
        }
    }
}
