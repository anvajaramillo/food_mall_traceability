package com.food.mall.traceability.domain.commonutil;

import java.time.Clock;
import java.time.ZonedDateTime;

public class DateUtil {

    private final Clock clock;

    public DateUtil(Clock clock) {
        this.clock = clock;
    }

    // Current date and time with nanoseconds and the zone of the injected clock (America/Bogota)
    public ZonedDateTime now() {
        return ZonedDateTime.now(clock);
    }
}