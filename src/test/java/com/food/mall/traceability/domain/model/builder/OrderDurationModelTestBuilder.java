package com.food.mall.traceability.domain.model.builder;

import com.food.mall.traceability.domain.model.OrderDurationModel;
import com.food.mall.traceability.domain.usecase.TraceUseCase;

import java.time.Duration;
import java.time.ZonedDateTime;

// same values as TraceModelTestBuilder.aReadyTrace(): READY as last status and 40 minutes (INIT_AT -> END_AT)
public class OrderDurationModelTestBuilder {

    public static final Duration DURATION = Duration.ofMinutes(40);

    private Long orderId = 1L;
    private Long employeeId = 7L;
    private String status = TraceUseCase.READY_STATUS;
    private ZonedDateTime initAt = TraceModelTestBuilder.INIT_AT;
    private ZonedDateTime endAt = TraceModelTestBuilder.END_AT;
    private Duration duration = DURATION;

    private OrderDurationModelTestBuilder() {
    }

    // Order that went through READY
    public static OrderDurationModelTestBuilder anOrderDuration() {
        return new OrderDurationModelTestBuilder();
    }

    public OrderDurationModelTestBuilder withOrderId(Long orderId) {
        this.orderId = orderId;
        return this;
    }

    public OrderDurationModelTestBuilder withEmployeeId(Long employeeId) {
        this.employeeId = employeeId;
        return this;
    }

    public OrderDurationModelTestBuilder withStatus(String status) {
        this.status = status;
        return this;
    }

    public OrderDurationModelTestBuilder withInitAt(ZonedDateTime initAt) {
        this.initAt = initAt;
        return this;
    }

    public OrderDurationModelTestBuilder withEndAt(ZonedDateTime endAt) {
        this.endAt = endAt;
        return this;
    }

    public OrderDurationModelTestBuilder withDuration(Duration duration) {
        this.duration = duration;
        return this;
    }

    public OrderDurationModel build() {
        return OrderDurationModel.builder()
                .orderId(orderId)
                .employeeId(employeeId)
                .status(status)
                .initAt(initAt)
                .endAt(endAt)
                .duration(duration)
                .build();
    }
}
