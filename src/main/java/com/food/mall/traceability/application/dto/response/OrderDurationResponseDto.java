package com.food.mall.traceability.application.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.ZonedDateTime;

// employeeId, endAt and duration are left out when they do not exist yet
@JsonInclude(JsonInclude.Include.NON_NULL)
public record OrderDurationResponseDto(
        Long orderId,
        Long employeeId,
        String status,
        ZonedDateTime initAt,
        ZonedDateTime endAt,
        DurationResponseDto duration
) {
}
