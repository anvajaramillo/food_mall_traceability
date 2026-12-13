package com.food.mall.traceability.application.mapper;

import com.food.mall.traceability.application.dto.response.DurationResponseDto;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Duration;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class IDurationDtoMapperTest {

    // default method only: an anonymous implementation is enough to test it
    private static final IDurationDtoMapper mapper = new IDurationDtoMapper() {
    };

    private static Stream<Arguments> durations() {
        return Stream.of(
                // 0 minutes and 2 seconds
                Arguments.of(Duration.ofSeconds(2), new DurationResponseDto(0, 2)),
                // 1 minute and 2 seconds
                Arguments.of(Duration.ofSeconds(62), new DurationResponseDto(1, 2)),
                // exact minutes
                Arguments.of(Duration.ofMinutes(40), new DurationResponseDto(40, 0)),
                // more than one hour stays in minutes
                Arguments.of(Duration.ofHours(1).plusMinutes(1).plusSeconds(5), new DurationResponseDto(61, 5)),
                Arguments.of(Duration.ZERO, new DurationResponseDto(0, 0)));
    }

    @ParameterizedTest
    @MethodSource("durations")
    void toDurationResponseShouldSplitTheDurationInMinutesAndSeconds(Duration duration, DurationResponseDto expected) {
        assertEquals(expected, mapper.toDurationResponse(duration));
    }

    @Test
    void toDurationResponseShouldReturnNullWhenThereIsNoDuration() {
        assertNull(mapper.toDurationResponse(null));
    }
}
