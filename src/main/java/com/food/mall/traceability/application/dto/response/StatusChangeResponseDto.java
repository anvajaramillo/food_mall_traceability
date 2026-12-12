package com.food.mall.traceability.application.dto.response;

import java.time.ZonedDateTime;

public record StatusChangeResponseDto(
        String status,
        ZonedDateTime dateTime
) {
}
