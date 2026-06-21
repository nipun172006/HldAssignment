package com.hld.typeahead.dataset;

import com.hld.typeahead.database.DatabaseConnectionFactory;
import com.hld.typeahead.database.SchemaInitializer;
import com.hld.typeahead.normalization.NormalizedQuery;
import com.hld.typeahead.normalization.QueryNormalizer;
import com.hld.typeahead.normalization.QueryValidationException;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;

public class DatasetLoader {

    private static final int INVALID_MESSAGE_LIMIT = 10;

    private final Supplier<Instant> clock;

    public DatasetLoader() {
        this(Instant::now);
    }

    public DatasetLoader(Supplier<Instant> clock) {
        this.clock = clock;
    }

    public DatasetLoadResult load(DatasetLoadRequest request) {
        long startedAt = System.nanoTime();
        QueryNormalizer normalizer = new QueryNormalizer(request.queryMaxLength());
        ParseResult parseResult = parseCsv(request.csvPath(), normalizer);

        DatabaseConnectionFactory connectionFactory =
                new DatabaseConnectionFactory(request.databasePath(), request.busyTimeoutMs());
        new SchemaInitializer(connectionFactory).initialize();

        long affectedRows = persist(connectionFactory, parseResult.aggregates(), request.mode(), request.batchSize());
        long finalDatabaseQueryCount = countQueries(connectionFactory);
        long elapsedMilliseconds = (System.nanoTime() - startedAt) / 1_000_000;

        return new DatasetLoadResult(
                request.csvPath().toAbsolutePath().normalize(),
                connectionFactory.resolvedDatabasePath(),
                request.mode(),
                parseResult.rowsRead(),
                parseResult.validRows(),
                parseResult.invalidRows(),
                parseResult.duplicateRowsAggregated(),
                parseResult.aggregates().size(),
                affectedRows,
                finalDatabaseQueryCount,
                elapsedMilliseconds,
                parseResult.invalidRowMessages()
        );
    }

    private ParseResult parseCsv(java.nio.file.Path csvPath, QueryNormalizer normalizer) {
        if (!Files.isRegularFile(csvPath)) {
            throw new DatasetLoadException("CSV file does not exist: " + csvPath);
        }

        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .setIgnoreEmptyLines(true)
                .get();

        try (
                Reader reader = Files.newBufferedReader(csvPath, StandardCharsets.UTF_8);
                CSVParser parser = CSVParser.builder().setReader(reader).setFormat(format).get()
        ) {
            String queryHeader = findRequiredHeader(parser, "query");
            String countHeader = findRequiredHeader(parser, "count");
            return parseRecords(parser, queryHeader, countHeader, normalizer);
        } catch (IOException ex) {
            throw new DatasetLoadException("Failed to read CSV file: " + csvPath, ex);
        }
    }

    private String findRequiredHeader(CSVParser parser, String requiredHeader) {
        for (String header : parser.getHeaderMap().keySet()) {
            if (header != null && header.trim().equals(requiredHeader)) {
                return header;
            }
        }
        throw new DatasetLoadException("CSV is missing required header: " + requiredHeader);
    }

    private ParseResult parseRecords(
            CSVParser parser,
            String queryHeader,
            String countHeader,
            QueryNormalizer normalizer
    ) {
        Map<String, QueryAggregate> aggregates = new LinkedHashMap<>();
        List<String> invalidMessages = new java.util.ArrayList<>();
        long rowsRead = 0;
        long validRows = 0;
        long invalidRows = 0;
        long duplicateRowsAggregated = 0;

        for (CSVRecord record : parser) {
            rowsRead++;
            try {
                String rawQuery = record.get(queryHeader);
                String rawCount = record.get(countHeader);
                NormalizedQuery normalizedQuery = normalizer.normalize(rawQuery);
                long count = parseCount(rawCount, record.getRecordNumber());

                QueryAggregate existing = aggregates.get(normalizedQuery.normalizedQuery());
                if (existing == null) {
                    aggregates.put(
                            normalizedQuery.normalizedQuery(),
                            new QueryAggregate(normalizedQuery.displayQuery(), normalizedQuery.normalizedQuery(), count)
                    );
                } else {
                    existing.addCount(count);
                    duplicateRowsAggregated++;
                }
                validRows++;
            } catch (IllegalArgumentException | QueryValidationException ex) {
                invalidRows++;
                if (invalidMessages.size() < INVALID_MESSAGE_LIMIT) {
                    invalidMessages.add("Row " + record.getRecordNumber() + ": " + ex.getMessage());
                }
            }
        }

        return new ParseResult(
                aggregates,
                rowsRead,
                validRows,
                invalidRows,
                duplicateRowsAggregated,
                invalidMessages
        );
    }

    private long parseCount(String rawCount, long recordNumber) {
        if (rawCount == null || rawCount.trim().isEmpty()) {
            throw new IllegalArgumentException("Count is required.");
        }

        try {
            long count = Long.parseLong(rawCount.trim());
            if (count < 0) {
                throw new IllegalArgumentException("Count must be non-negative.");
            }
            return count;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Count must be a non-negative integer at row " + recordNumber + ".");
        }
    }

    private long persist(
            DatabaseConnectionFactory connectionFactory,
            Map<String, QueryAggregate> aggregates,
            DatasetLoadMode mode,
            int batchSize
    ) {
        if (aggregates.isEmpty()) {
            return 0;
        }

        String sql = mode == DatasetLoadMode.REPLACE ? replaceSql() : addSql();
        String timestamp = clock.get().toString();

        try (Connection connection = connectionFactory.openConnection()) {
            boolean originalAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                int pending = 0;
                long affectedRows = 0;
                for (QueryAggregate aggregate : aggregates.values()) {
                    statement.setString(1, aggregate.displayQuery());
                    statement.setString(2, aggregate.normalizedQuery());
                    statement.setLong(3, aggregate.totalCount());
                    statement.setString(4, timestamp);
                    statement.setString(5, timestamp);
                    statement.addBatch();
                    pending++;

                    if (pending >= batchSize) {
                        affectedRows += sumBatchResult(statement.executeBatch());
                        pending = 0;
                    }
                }

                if (pending > 0) {
                    affectedRows += sumBatchResult(statement.executeBatch());
                }

                connection.commit();
                connection.setAutoCommit(originalAutoCommit);
                return affectedRows;
            } catch (SQLException ex) {
                connection.rollback();
                throw new DatasetLoadException("Failed to persist dataset rows; transaction was rolled back.", ex);
            } finally {
                if (!connection.isClosed()) {
                    connection.setAutoCommit(originalAutoCommit);
                }
            }
        } catch (SQLException ex) {
            throw new DatasetLoadException("Failed to open database for dataset loading.", ex);
        }
    }

    private long sumBatchResult(int[] results) {
        long total = 0;
        for (int result : results) {
            if (result > 0) {
                total += result;
            } else if (result == PreparedStatement.SUCCESS_NO_INFO) {
                total++;
            }
        }
        return total;
    }

    private long countQueries(DatabaseConnectionFactory connectionFactory) {
        try (
                Connection connection = connectionFactory.openConnection();
                PreparedStatement statement = connection.prepareStatement("SELECT COUNT(*) FROM queries");
                ResultSet resultSet = statement.executeQuery()
        ) {
            return resultSet.next() ? resultSet.getLong(1) : 0;
        } catch (SQLException ex) {
            throw new DatasetLoadException("Failed to count database queries after load.", ex);
        }
    }

    private String replaceSql() {
        return """
                INSERT INTO queries(query, normalized_query, total_count, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?)
                ON CONFLICT(normalized_query) DO UPDATE SET
                    query = excluded.query,
                    total_count = excluded.total_count,
                    updated_at = excluded.updated_at
                """;
    }

    private String addSql() {
        return """
                INSERT INTO queries(query, normalized_query, total_count, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?)
                ON CONFLICT(normalized_query) DO UPDATE SET
                    query = excluded.query,
                    total_count = queries.total_count + excluded.total_count,
                    updated_at = excluded.updated_at
                """;
    }

    private record ParseResult(
            Map<String, QueryAggregate> aggregates,
            long rowsRead,
            long validRows,
            long invalidRows,
            long duplicateRowsAggregated,
            List<String> invalidRowMessages
    ) {
    }

    private static final class QueryAggregate {
        private final String displayQuery;
        private final String normalizedQuery;
        private long totalCount;

        private QueryAggregate(String displayQuery, String normalizedQuery, long totalCount) {
            this.displayQuery = displayQuery;
            this.normalizedQuery = normalizedQuery;
            this.totalCount = totalCount;
        }

        private String displayQuery() {
            return displayQuery;
        }

        private String normalizedQuery() {
            return normalizedQuery;
        }

        private long totalCount() {
            return totalCount;
        }

        private void addCount(long count) {
            totalCount += count;
        }
    }
}
