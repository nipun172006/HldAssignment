package com.hld.typeahead.normalization;

import com.hld.typeahead.config.AppProperties;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class QueryNormalizer {

    private final int maxCodePoints;

    @Autowired
    public QueryNormalizer(AppProperties appProperties) {
        this(appProperties.queryMaxLength());
    }

    public QueryNormalizer(int maxCodePoints) {
        if (maxCodePoints <= 0) {
            throw new IllegalArgumentException("Query maximum length must be positive.");
        }
        this.maxCodePoints = maxCodePoints;
    }

    public NormalizedQuery normalize(String rawQuery) {
        if (rawQuery == null) {
            throw new QueryValidationException("Query is required.");
        }

        String displayQuery = cleanWhitespace(rawQuery);
        if (displayQuery.isEmpty()) {
            throw new QueryValidationException("Query must not be empty.");
        }

        int codePointCount = displayQuery.codePointCount(0, displayQuery.length());
        if (codePointCount > maxCodePoints) {
            throw new QueryValidationException(
                    "Query must be at most " + maxCodePoints + " Unicode code points.");
        }

        return new NormalizedQuery(displayQuery, displayQuery.toLowerCase(Locale.ROOT));
    }

    private String cleanWhitespace(String rawQuery) {
        StringBuilder cleaned = new StringBuilder(rawQuery.length());
        boolean pendingSpace = false;

        for (int offset = 0; offset < rawQuery.length(); ) {
            int codePoint = rawQuery.codePointAt(offset);
            if (Character.isWhitespace(codePoint)) {
                if (!cleaned.isEmpty()) {
                    pendingSpace = true;
                }
            } else {
                if (pendingSpace) {
                    cleaned.append(' ');
                    pendingSpace = false;
                }
                cleaned.appendCodePoint(codePoint);
            }
            offset += Character.charCount(codePoint);
        }

        return cleaned.toString();
    }
}
