package com.hld.typeahead.dataset;

import com.hld.typeahead.normalization.NormalizedQuery;
import com.hld.typeahead.normalization.QueryNormalizer;
import com.hld.typeahead.normalization.QueryValidationException;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;

public class DemoDatasetGenerator {

    public static final int DEFAULT_ROWS = 120_000;
    public static final long DEFAULT_SEED = 2028L;
    private static final int DEFAULT_QUERY_MAX_LENGTH = 200;

    private static final List<String> REQUIRED_QUERIES = List.of(
            "iphone",
            "iphone 15",
            "iphone charger",
            "iphone case",
            "java",
            "java tutorial",
            "java collections",
            "java spring boot",
            "machine learning",
            "machine learning course",
            "data structures",
            "data structures in java",
            "laptop",
            "gaming laptop",
            "wireless headphones",
            "restaurants near me",
            "weather today"
    );

    private static final List<String> TOPICS = List.of(
            "iphone", "android phone", "laptop", "gaming laptop", "wireless headphones", "smart watch",
            "tablet", "camera", "monitor", "keyboard", "mouse", "router", "printer", "office chair",
            "standing desk", "java", "python", "javascript", "spring boot", "react", "machine learning",
            "deep learning", "data science", "data structures", "algorithms", "system design",
            "distributed systems", "database indexing", "sql", "sqlite", "cloud computing", "networking",
            "cyber security", "devops", "docker", "kubernetes", "linux", "git", "api design",
            "microservices", "restaurants", "coffee shops", "hotels", "flights", "weather", "movies",
            "fitness", "yoga", "running shoes", "backpack", "water bottle", "books", "online courses",
            "music lessons", "guitar", "piano", "calculus", "statistics", "english grammar", "resume",
            "interview questions", "project management", "digital marketing", "finance", "tax filing",
            "insurance", "home loan", "stock market", "mutual funds", "electric cars", "bicycle",
            "home workout", "healthy recipes", "travel guide", "visa appointment", "college admissions",
            "scholarships", "exam preparation", "coding bootcamp", "mobile app development"
    );

    private static final List<String> INTENTS = List.of(
            "tutorial", "course", "price", "review", "near me", "for beginners", "online", "in java",
            "examples", "guide", "best", "cheap", "latest", "top rated", "comparison", "setup",
            "installation", "interview questions", "practice", "certification", "jobs", "salary",
            "roadmap", "book", "pdf", "template", "tools", "ideas", "checklist", "definition"
    );

    private static final List<String> MODIFIERS = List.of(
            "best", "latest", "affordable", "premium", "beginner", "advanced", "complete", "quick",
            "practical", "hands on", "2024", "2025", "2026", "with examples", "step by step",
            "free", "paid", "local", "trusted", "popular", "compact", "portable", "professional",
            "student", "enterprise", "weekend", "one day", "monthly", "annual", "certified"
    );

    private static final List<String> LOCATIONS = List.of(
            "new york", "san francisco", "seattle", "austin", "boston", "chicago", "dallas",
            "denver", "los angeles", "miami", "atlanta", "phoenix", "portland", "san diego",
            "washington dc", "mumbai", "delhi", "bangalore", "hyderabad", "chennai", "pune",
            "kolkata", "london", "toronto", "sydney", "singapore", "dubai", "berlin", "paris",
            "tokyo", "near me", "online"
    );

    private static final List<String> BRANDS = List.of(
            "apple", "samsung", "sony", "dell", "hp", "lenovo", "asus", "acer", "google",
            "microsoft", "logitech", "canon", "nikon", "bose", "jbl", "oneplus", "xiaomi",
            "anker", "amazon", "ikea"
    );

    private static final List<String> LEVELS = List.of(
            "beginner", "intermediate", "advanced", "professional", "student", "expert",
            "kids", "college", "enterprise", "certification"
    );

    private final QueryNormalizer normalizer;

    public DemoDatasetGenerator() {
        this(new QueryNormalizer(DEFAULT_QUERY_MAX_LENGTH));
    }

    public DemoDatasetGenerator(QueryNormalizer normalizer) {
        this.normalizer = normalizer;
    }

    public DemoDatasetGenerationResult generate(Path outputPath, int requestedRows, long seed) {
        if (requestedRows <= 0) {
            throw new IllegalArgumentException("Requested rows must be positive.");
        }

        long startedAt = System.nanoTime();
        Path resolvedOutputPath = outputPath.toAbsolutePath().normalize();
        createParentDirectory(resolvedOutputPath);

        Random random = new Random(seed);
        LinkedHashMap<String, GeneratedQuery> generated = new LinkedHashMap<>();

        addRequiredQueries(generated, random);
        int attempts = 0;
        int maxAttempts = requestedRows * 100;
        while (generated.size() < requestedRows && attempts < maxAttempts) {
            attempts++;
            addCandidate(generated, random);
        }

        if (generated.size() < requestedRows) {
            throw new IllegalStateException("Unable to generate enough distinct normalized queries.");
        }

        long minCount = Long.MAX_VALUE;
        long maxCount = Long.MIN_VALUE;
        try (
                BufferedWriter writer = Files.newBufferedWriter(resolvedOutputPath, StandardCharsets.UTF_8);
                CSVPrinter printer = new CSVPrinter(writer, CSVFormat.DEFAULT.builder().setHeader("query", "count").get())
        ) {
            int index = 0;
            for (GeneratedQuery generatedQuery : generated.values()) {
                if (index >= requestedRows) {
                    break;
                }
                printer.printRecord(generatedQuery.displayQuery(), generatedQuery.count());
                minCount = Math.min(minCount, generatedQuery.count());
                maxCount = Math.max(maxCount, generatedQuery.count());
                index++;
            }
        } catch (IOException ex) {
            throw new DatasetLoadException("Failed to write demo dataset: " + resolvedOutputPath, ex);
        }

        long elapsedMilliseconds = (System.nanoTime() - startedAt) / 1_000_000;
        return new DemoDatasetGenerationResult(
                resolvedOutputPath,
                requestedRows,
                requestedRows,
                seed,
                minCount,
                maxCount,
                elapsedMilliseconds
        );
    }

    private void addRequiredQueries(Map<String, GeneratedQuery> generated, Random random) {
        for (String requiredQuery : REQUIRED_QUERIES) {
            add(generated, requiredQuery, nextCount(generated.size(), random));
        }
    }

    private void addCandidate(Map<String, GeneratedQuery> generated, Random random) {
        String topic = pick(TOPICS, random);
        String intent = pick(INTENTS, random);
        String modifier = pick(MODIFIERS, random);
        String location = pick(LOCATIONS, random);
        String brand = pick(BRANDS, random);
        String level = pick(LEVELS, random);
        int year = 2020 + random.nextInt(9);
        int variant = random.nextInt(12);

        String candidate = switch (variant) {
            case 0 -> topic + " " + intent;
            case 1 -> modifier + " " + topic;
            case 2 -> topic + " " + intent + " " + location;
            case 3 -> brand + " " + topic + " " + intent;
            case 4 -> topic + " " + level + " " + intent;
            case 5 -> modifier + " " + topic + " " + intent;
            case 6 -> topic + " " + year + " " + intent;
            case 7 -> brand + " " + modifier + " " + topic;
            case 8 -> topic + " " + intent + " for " + level;
            case 9 -> modifier + " " + topic + " " + location;
            case 10 -> topic + " " + location + " " + year;
            default -> brand + " " + topic + " " + level + " " + intent;
        };

        add(generated, candidate, nextCount(generated.size(), random));
    }

    private void add(Map<String, GeneratedQuery> generated, String query, long count) {
        try {
            NormalizedQuery normalizedQuery = normalizer.normalize(query);
            generated.putIfAbsent(
                    normalizedQuery.normalizedQuery(),
                    new GeneratedQuery(normalizedQuery.displayQuery(), normalizedQuery.normalizedQuery(), count)
            );
        } catch (QueryValidationException ignored) {
            // Structured components are expected to be valid; skip any future over-long combination defensively.
        }
    }

    private long nextCount(int index, Random random) {
        if (index < 50) {
            return 100_000L + random.nextInt(900_000);
        }
        if (index < 5_000) {
            return 2_000L + random.nextInt(98_000);
        }
        return 1L + random.nextInt(1_999);
    }

    private String pick(List<String> values, Random random) {
        return values.get(random.nextInt(values.size()));
    }

    private void createParentDirectory(Path outputPath) {
        Path parent = outputPath.getParent();
        if (parent == null) {
            return;
        }

        try {
            Files.createDirectories(parent);
        } catch (IOException ex) {
            throw new DatasetLoadException("Failed to create output directory: " + parent, ex);
        }
    }

    private record GeneratedQuery(
            String displayQuery,
            String normalizedQuery,
            long count
    ) {
    }
}
