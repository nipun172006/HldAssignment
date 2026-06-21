package com.hld.typeahead.database;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
public class DatabaseStartupInitializer implements ApplicationRunner {

    private static final Logger LOGGER = LoggerFactory.getLogger(DatabaseStartupInitializer.class);

    private final DatabaseConnectionFactory connectionFactory;
    private final SchemaInitializer schemaInitializer;

    public DatabaseStartupInitializer(
            DatabaseConnectionFactory connectionFactory,
            SchemaInitializer schemaInitializer
    ) {
        this.connectionFactory = connectionFactory;
        this.schemaInitializer = schemaInitializer;
    }

    @Override
    public void run(ApplicationArguments args) {
        schemaInitializer.initialize();
        LOGGER.info("SQLite schema ready at {}", connectionFactory.resolvedDatabasePath());
    }
}
