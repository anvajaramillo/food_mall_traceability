package com.food.mall.traceability.application.dto.builder.response;

import com.food.mall.traceability.application.dto.response.StatusChangeResponseDto;
import com.food.mall.traceability.application.dto.response.TraceResponseDto;
import com.food.mall.traceability.domain.model.builder.StatusChangeModelTestBuilder;
import com.food.mall.traceability.domain.model.builder.TraceModelTestBuilder;

import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;

// same values as TraceModelTestBuilder, with only the fields returned to the client
public class TraceResponseDtoTestBuilder {

    private Long orderId = 1L;
    private ZonedDateTime initAt = TraceModelTestBuilder.INIT_AT;
    private ZonedDateTime endAt = null;
    private List<StatusChangeResponseDto> history = List.of(
            new StatusChangeResponseDto(StatusChangeModelTestBuilder.STATUS, StatusChangeModelTestBuilder.DATE_TIME));

    private TraceResponseDtoTestBuilder() {
    }

    // Order with the first status (PENDING): no end date
    public static TraceResponseDtoTestBuilder aTraceResponse() {
        return new TraceResponseDtoTestBuilder();
    }

    // Delivered order: with end date
    public static TraceResponseDtoTestBuilder aDeliveredTraceResponse() {
        return aTraceResponse().withEndAt(TraceModelTestBuilder.END_AT);
    }

    public TraceResponseDtoTestBuilder withOrderId(Long orderId) {
        this.orderId = orderId;
        return this;
    }

    public TraceResponseDtoTestBuilder withInitAt(ZonedDateTime initAt) {
        this.initAt = initAt;
        return this;
    }

    public TraceResponseDtoTestBuilder withEndAt(ZonedDateTime endAt) {
        this.endAt = endAt;
        return this;
    }

    public TraceResponseDtoTestBuilder withHistory(List<StatusChangeResponseDto> history) {
        this.history = history;
        return this;
    }

    public TraceResponseDto build() {
        // mutable copy, null only if a test sets it that way
        return new TraceResponseDto(orderId, initAt, endAt, history == null ? null : new ArrayList<>(history));
    }
}
