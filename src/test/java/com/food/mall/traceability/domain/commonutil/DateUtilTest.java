package com.food.mall.traceability.domain.commonutil;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DateUtilTest {

    private static final ZoneId BOGOTA = ZoneId.of("America/Bogota");
    // 2026-12-11T20:00:15.123456789Z = 15:00:15.123456789 in Bogota
    private static final Instant INSTANT = Instant.parse("2026-12-11T20:00:15.123456789Z");

    private final DateUtil dateUtil = new DateUtil(Clock.fixed(INSTANT, BOGOTA));

    @Test
    void nowShouldReturnTheInstantOfTheClock() {
        assertEquals(INSTANT, dateUtil.now().toInstant());
    }

    @Test
    void nowShouldUseTheZoneOfTheClock() {
        ZonedDateTime expected = ZonedDateTime.of(2026, 12, 11, 15, 0, 15, 123456789, BOGOTA);

        ZonedDateTime result = dateUtil.now();

        // same local time and zone, not only the same instant
        assertEquals(expected, result);
        assertEquals(BOGOTA, result.getZone());
    }

    @Test
    void nowShouldKeepTheNanoseconds() {
        assertEquals(123456789, dateUtil.now().getNano());
    }
}
