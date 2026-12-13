package com.food.mall.traceability.application.mapper;

import com.food.mall.traceability.application.dto.response.DurationResponseDto;

import java.time.Duration;

// shared by the mappers that return durations: they extend it, so MapStruct uses this method
// for every Duration -> DurationResponseDto field (no injection needed, it is a default method)
public interface IDurationDtoMapper {

    // e.g. 1 minute and 2 seconds -> {"minutes": 1, "seconds": 2}
    default DurationResponseDto toDurationResponse(Duration duration) {
        return duration == null ? null : new DurationResponseDto(duration.toMinutes(), duration.toSecondsPart());
    }
}
