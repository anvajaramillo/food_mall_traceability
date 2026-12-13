package com.food.mall.traceability.application.dto.response;

// time split in minutes and seconds, e.g. 1 minute and 2 seconds -> {"minutes": 1, "seconds": 2}
public record DurationResponseDto(
        long minutes,
        int seconds
) {
}
