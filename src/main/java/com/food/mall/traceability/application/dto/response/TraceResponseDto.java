package com.food.mall.traceability.application.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.ZonedDateTime;
import java.util.List;

// endAt is left out while the order is still in progress
@JsonInclude(JsonInclude.Include.NON_NULL)
public record TraceResponseDto(
        Long orderId,
        ZonedDateTime initAt,
        ZonedDateTime endAt,
        List<StatusChangeResponseDto> history
) {
}
