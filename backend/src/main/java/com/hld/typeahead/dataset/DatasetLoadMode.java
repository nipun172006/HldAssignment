package com.hld.typeahead.dataset;

import java.util.Locale;

public enum DatasetLoadMode {
    REPLACE,
    ADD;

    public static DatasetLoadMode fromCliValue(String value) {
        if (value == null) {
            throw new IllegalArgumentException("Load mode is required.");
        }

        return switch (value.trim().toLowerCase(Locale.ROOT)) {
            case "replace" -> REPLACE;
            case "add" -> ADD;
            default -> throw new IllegalArgumentException("Load mode must be replace or add.");
        };
    }

    public String cliValue() {
        return name().toLowerCase(Locale.ROOT);
    }
}
