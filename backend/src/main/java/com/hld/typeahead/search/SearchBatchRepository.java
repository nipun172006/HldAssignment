package com.hld.typeahead.search;

import com.hld.typeahead.database.DatabaseConnectionFactory;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Set;
import org.springframework.stereotype.Repository;

@Repository
public class SearchBatchRepository {

    private static final String UPSERT_QUERY_SQL = """
            INSERT INTO queries (
                query,
                normalized_query,
                total_count,
                created_at,
                updated_at
            )
            VALUES (?, ?, ?, ?, ?)
            ON CONFLICT(normalized_query) DO UPDATE SET
                total_count = queries.total_count + excluded.total_count,
                updated_at = excluded.updated_at
            """;

    private static final String UPSERT_RECENT_SQL = """
            INSERT INTO recent_query_counts (
                normalized_query,
                bucket_start,
                count
            )
            VALUES (?, ?, ?)
            ON CONFLICT(normalized_query, bucket_start) DO UPDATE SET
                count = recent_query_counts.count + excluded.count
            """;

    private final DatabaseConnectionFactory connectionFactory;
    private final Clock clock;

    public SearchBatchRepository(DatabaseConnectionFactory connectionFactory, Clock clock) {
        this.connectionFactory = connectionFactory;
        this.clock = clock;
    }

    public BatchPersistenceResult persist(BatchSnapshot snapshot, Instant bucketStart) {
        if (snapshot.isEmpty()) {
            return new BatchPersistenceResult(0, 0, Set.of(), bucketStart, 0);
        }

        long startedAt = System.nanoTime();
        String timestamp = clock.instant().toString();
        String bucket = bucketStart.toString();
        Set<String> changedQueries = new LinkedHashSet<>();

        try (Connection connection = connectionFactory.openConnection()) {
            boolean originalAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try (
                    PreparedStatement queryStatement = connection.prepareStatement(UPSERT_QUERY_SQL);
                    PreparedStatement recentStatement = connection.prepareStatement(UPSERT_RECENT_SQL)
            ) {
                for (PendingSearchUpdate update : snapshot.updates()) {
                    queryStatement.setString(1, update.displayQuery());
                    queryStatement.setString(2, update.normalizedQuery());
                    queryStatement.setLong(3, update.increment());
                    queryStatement.setString(4, timestamp);
                    queryStatement.setString(5, timestamp);
                    queryStatement.addBatch();

                    recentStatement.setString(1, update.normalizedQuery());
                    recentStatement.setString(2, bucket);
                    recentStatement.setLong(3, update.increment());
                    recentStatement.addBatch();

                    changedQueries.add(update.normalizedQuery());
                }

                queryStatement.executeBatch();
                recentStatement.executeBatch();
                connection.commit();
                connection.setAutoCommit(originalAutoCommit);

                long elapsedMilliseconds = (System.nanoTime() - startedAt) / 1_000_000;
                return new BatchPersistenceResult(
                        snapshot.totalEventCount(),
                        snapshot.uniqueQueryCount(),
                        changedQueries,
                        bucketStart,
                        elapsedMilliseconds
                );
            } catch (SQLException ex) {
                connection.rollback();
                throw new SearchPersistenceException("Failed to persist search batch.", ex);
            } finally {
                if (!connection.isClosed()) {
                    connection.setAutoCommit(originalAutoCommit);
                }
            }
        } catch (SQLException ex) {
            throw new SearchPersistenceException("Failed to persist search batch.", ex);
        }
    }
}
