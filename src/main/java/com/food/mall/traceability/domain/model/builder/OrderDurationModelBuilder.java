package com.food.mall.traceability.domain.model.builder;

import com.food.mall.traceability.domain.model.OrderDurationModel;
import com.food.mall.traceability.domain.model.StatusChangeModel;
import com.food.mall.traceability.domain.model.TraceModel;

import java.time.Duration;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

public class OrderDurationModelBuilder {

    private Long orderId;
    private Long employeeId;
    private String status;
    private ZonedDateTime initAt;
    private ZonedDateTime endAt;
    private Duration duration;

    private OrderDurationModelBuilder() {
    }

    public static OrderDurationModel aOrderDurationModel(TraceModel trace) {
        return new OrderDurationModelBuilder().withTraceModel(trace).build();
    }

    OrderDurationModelBuilder withTraceModel(TraceModel trace) {
        this.orderId = trace.getOrderId();
        this.employeeId = trace.getEmployeeId();
        this.status = lastStatus(trace);
        this.initAt = trace.getInitAt();
        this.endAt = trace.getEndAt();
        this.duration = durationOf(trace);
        return this;
    }

    // the history is appended in order, so the last entry is the current status
    private String lastStatus(TraceModel trace) {
        List<StatusChangeModel> history = trace.getHistory();
        return history == null || history.isEmpty() ? null : history.getLast().status();
    }

    public static Duration durationOf(TraceModel trace) {
        return Duration.between(trace.getInitAt(), trace.getEndAt()).truncatedTo(ChronoUnit.SECONDS);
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
