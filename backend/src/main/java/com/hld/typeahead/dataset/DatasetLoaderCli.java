package com.hld.typeahead.dataset;

import java.io.PrintStream;
import java.nio.file.Path;

public class DatasetLoaderCli {

    private static final int DEFAULT_BATCH_SIZE = 1000;
    private static final int DEFAULT_QUERY_MAX_LENGTH = 200;
    private static final int DEFAULT_BUSY_TIMEOUT_MS = 5000;

    public static void main(String[] args) {
        int exitCode = run(args, System.out, System.err);
        if (exitCode != 0) {
            System.exit(exitCode);
        }
    }

    static int run(String[] args, PrintStream out, PrintStream err) {
        try {
            Arguments parsed = parseArgs(args);
            DatasetLoadRequest request = new DatasetLoadRequest(
                    parsed.csvPath,
                    parsed.databasePath,
                    parsed.mode,
                    parsed.batchSize,
                    DEFAULT_QUERY_MAX_LENGTH,
                    DEFAULT_BUSY_TIMEOUT_MS
            );
            DatasetLoadResult result = new DatasetLoader().load(request);
            out.println(result.toDisplayString(parsed.batchSize));
            return 0;
        } catch (IllegalArgumentException | DatasetLoadException ex) {
            err.println(ex.getMessage());
            err.println(usage());
            return 1;
        }
    }

    private static Arguments parseArgs(String[] args) {
        Path csvPath = null;
        Path databasePath = null;
        DatasetLoadMode mode = DatasetLoadMode.REPLACE;
        int batchSize = DEFAULT_BATCH_SIZE;

        for (int index = 0; index < args.length; index++) {
            String arg = args[index];
            switch (arg) {
                case "--csv" -> csvPath = Path.of(nextValue(args, ++index, "--csv"));
                case "--db" -> databasePath = Path.of(nextValue(args, ++index, "--db"));
                case "--mode" -> mode = DatasetLoadMode.fromCliValue(nextValue(args, ++index, "--mode"));
                case "--batch-size" -> batchSize = parsePositiveInt(nextValue(args, ++index, "--batch-size"), "Batch size");
                case "--help", "-h" -> throw new IllegalArgumentException(usage());
                default -> throw new IllegalArgumentException("Unknown argument: " + arg);
            }
        }

        if (csvPath == null) {
            throw new IllegalArgumentException("--csv is required.");
        }
        if (databasePath == null) {
            throw new IllegalArgumentException("--db is required.");
        }

        return new Arguments(csvPath, databasePath, mode, batchSize);
    }

    private static String nextValue(String[] args, int index, String flag) {
        if (index >= args.length || args[index].startsWith("--")) {
            throw new IllegalArgumentException(flag + " requires a value.");
        }
        return args[index];
    }

    private static int parsePositiveInt(String value, String label) {
        try {
            int parsed = Integer.parseInt(value);
            if (parsed <= 0) {
                throw new IllegalArgumentException(label + " must be positive.");
            }
            return parsed;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(label + " must be an integer.");
        }
    }

    private static String usage() {
        return """
                Usage:
                  DatasetLoaderCli --csv <path> --db <path> [--mode replace|add] [--batch-size <number>]
                Defaults:
                  --mode replace
                  --batch-size 1000
                """;
    }

    private record Arguments(
            Path csvPath,
            Path databasePath,
            DatasetLoadMode mode,
            int batchSize
    ) {
    }
}
