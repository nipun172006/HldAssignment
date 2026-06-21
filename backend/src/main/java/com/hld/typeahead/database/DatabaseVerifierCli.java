package com.hld.typeahead.database;

import java.io.PrintStream;
import java.nio.file.Path;

public class DatabaseVerifierCli {

    private static final int DEFAULT_BUSY_TIMEOUT_MS = 5000;

    public static void main(String[] args) {
        int exitCode = run(args, System.out, System.err);
        if (exitCode != 0) {
            System.exit(exitCode);
        }
    }

    static int run(String[] args, PrintStream out, PrintStream err) {
        try {
            Path databasePath = parseArgs(args);
            DatabaseConnectionFactory connectionFactory =
                    new DatabaseConnectionFactory(databasePath, DEFAULT_BUSY_TIMEOUT_MS);
            DatabaseVerificationResult result = new DatabaseVerifier(connectionFactory).verify();
            out.println(result.toDisplayString());
            return 0;
        } catch (IllegalArgumentException | DatabaseVerificationException ex) {
            err.println(ex.getMessage());
            err.println(usage());
            return 1;
        }
    }

    private static Path parseArgs(String[] args) {
        Path databasePath = null;
        for (int index = 0; index < args.length; index++) {
            String arg = args[index];
            switch (arg) {
                case "--db" -> databasePath = Path.of(nextValue(args, ++index, "--db"));
                case "--help", "-h" -> throw new IllegalArgumentException(usage());
                default -> throw new IllegalArgumentException("Unknown argument: " + arg);
            }
        }

        if (databasePath == null) {
            throw new IllegalArgumentException("--db is required.");
        }

        return databasePath;
    }

    private static String nextValue(String[] args, int index, String flag) {
        if (index >= args.length || args[index].startsWith("--")) {
            throw new IllegalArgumentException(flag + " requires a value.");
        }
        return args[index];
    }

    private static String usage() {
        return """
                Usage:
                  DatabaseVerifierCli --db <path>
                """;
    }
}
