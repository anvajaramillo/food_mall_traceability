package com.food.mall.traceability.application.dto.builder.response;

import com.food.mall.traceability.application.dto.response.DurationResponseDto;
import com.food.mall.traceability.application.dto.response.OrderDurationResponseDto;
import com.food.mall.traceability.domain.model.builder.TraceModelTestBuilder;
import com.food.mall.traceability.domain.usecase.TraceUseCase;

import java.time.ZonedDateTime;

// same values as OrderDurationModelTestBuilder: 40 minutes -> {"minutes": 40, "seconds": 0}
public class OrderDurationResponseDtoTestBuilder {

    private Long orderId = 1L;
    private Long employeeId = 7L;
    private String status = TraceUseCase.READY_STATUS;
    private ZonedDateTime initAt = TraceModelTestBuilder.INIT_AT;
    private ZonedDateTime endAt = TraceModelTestBuilder.END_AT;
    private DurationResponseDto duration = new DurationResponseDto(40, 0);

    private OrderDurationResponseDtoTestBuilder() {
    }

    // Order that went through READY
    public static OrderDurationResponseDtoTestBuilder anOrderDurationResponse() {
        return new OrderDurationResponseDtoTestBuilder();
    }

    public OrderDurationResponseDtoTestBuilder withOrderId(Long orderId) {
        this.orderId = orderId;
        return this;
    }

    public OrderDurationResponseDtoTestBuilder withEmployeeId(Long employeeId) {
        this.employeeId = employeeId;
        return this;
    }

    public OrderDurationResponseDtoTestBuilder withStatus(String status) {
        this.status = status;
        return this;
    }

    public OrderDurationResponseDtoTestBuilder withEndAt(ZonedDateTime endAt) {
        this.endAt = endAt;
        return this;
    }

    public OrderDurationResponseDtoTestBuilder withDuration(DurationResponseDto duration) {
        this.duration = duration;
        return this;
    }

    public OrderDurationResponseDto build() {
        return new OrderDurationResponseDto(orderId, employeeId, status, initAt, endAt, duration);
    }
}
