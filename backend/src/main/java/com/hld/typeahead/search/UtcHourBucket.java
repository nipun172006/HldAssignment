package com.hld.typeahead.search;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

public final class UtcHourBucket {

    private UtcHourBucket() {
    }

    public static Instant startOfHour(Instant instant) {
        return instant.truncatedTo(ChronoUnit.HOURS);
    }
}
