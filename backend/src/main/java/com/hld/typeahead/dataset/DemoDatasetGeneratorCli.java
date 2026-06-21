package com.hld.typeahead.dataset;

import java.io.PrintStream;
import java.nio.file.Path;

public class DemoDatasetGeneratorCli {

    public static void main(String[] args) {
        int exitCode = run(args, System.out, System.err);
        if (exitCode != 0) {
            System.exit(exitCode);
        }
    }

    static int run(String[] args, PrintStream out, PrintStream err) {
        try {
            Arguments parsed = parseArgs(args);
            DemoDatasetGenerationResult result =
                    new DemoDatasetGenerator().generate(parsed.outputPath, parsed.rows, parsed.seed);
            out.println(result.toDisplayString());
            return 0;
        } catch (IllegalArgumentException | DatasetLoadException | IllegalStateException ex) {
            err.println(ex.getMessage());
            err.println(usage());
            return 1;
        }
    }

    private static Arguments parseArgs(String[] args) {
        Path outputPath = null;
        int rows = DemoDatasetGenerator.DEFAULT_ROWS;
        long seed = DemoDatasetGenerator.DEFAULT_SEED;

        for (int index = 0; index < args.length; index++) {
            String arg = args[index];
            switch (arg) {
                case "--output" -> outputPath = Path.of(nextValue(args, ++index, "--output"));
                case "--rows" -> rows = parsePositiveInt(nextValue(args, ++index, "--rows"), "Rows");
                case "--seed" -> seed = parseLong(nextValue(args, ++index, "--seed"), "Seed");
                case "--help", "-h" -> throw new IllegalArgumentException(usage());
                default -> throw new IllegalArgumentException("Unknown argument: " + arg);
            }
        }

        if (outputPath == null) {
            throw new IllegalArgumentException("--output is required.");
        }

        return new Arguments(outputPath, rows, seed);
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

    private static long parseLong(String value, String label) {
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(label + " must be an integer.");
        }
    }

    private static String usage() {
        return """
                Usage:
                  DemoDatasetGeneratorCli --output <csv path> [--rows <number>] [--seed <number>]
                Defaults:
                  --rows 120000
                  --seed 2028
                """;
    }

    private record Arguments(Path outputPath, int rows, long seed) {
    }
}
