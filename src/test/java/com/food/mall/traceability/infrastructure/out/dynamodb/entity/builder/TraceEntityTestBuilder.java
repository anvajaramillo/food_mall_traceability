package com.food.mall.traceability.infrastructure.out.dynamodb.entity.builder;

import com.food.mall.traceability.infrastructure.out.dynamodb.entity.StatusChangeEntity;
import com.food.mall.traceability.infrastructure.out.dynamodb.entity.TraceEntity;

import java.util.ArrayList;
import java.util.List;

// same values as TraceModelTestBuilder, with the dates in the text format stored in DynamoDB
public class TraceEntityTestBuilder {

    public static final String INIT_AT = "2026-12-11T15:00:00.000000000-05:00[America/Bogota]";
    public static final String END_AT = "2026-12-11T15:40:00.000000000-05:00[America/Bogota]";

    private Long orderId = 1L;
    private Long restaurantId = 3L;
    private Long clientId = 12L;
    private Long ownerId = 2L;
    private Long employeeId = null;
    private String initAt = INIT_AT;
    private String endAt = null;
    private List<StatusChangeEntity> history = List.of(StatusChangeEntityTestBuilder.aStatusChangeEntity().build());

    private TraceEntityTestBuilder() {
    }

    // Trace with the first status (PENDING): no chef and no end date
    public static TraceEntityTestBuilder aTraceEntity() {
        return new TraceEntityTestBuilder();
    }

    // Trace of an order already taken by a chef
    public static TraceEntityTestBuilder anInPreparationTraceEntity() {
        return aTraceEntity().withEmployeeId(7L);
    }

    // Trace of a delivered order: chef and end date
    public static TraceEntityTestBuilder aDeliveredTraceEntity() {
        return anInPreparationTraceEntity().withEndAt(END_AT);
    }

    public TraceEntityTestBuilder withOrderId(Long orderId) {
        this.orderId = orderId;
        return this;
    }

    public TraceEntityTestBuilder withRestaurantId(Long restaurantId) {
        this.restaurantId = restaurantId;
        return this;
    }

    public TraceEntityTestBuilder withClientId(Long clientId) {
        this.clientId = clientId;
        return this;
    }

    public TraceEntityTestBuilder withOwnerId(Long ownerId) {
        this.ownerId = ownerId;
        return this;
    }

    public TraceEntityTestBuilder withEmployeeId(Long employeeId) {
        this.employeeId = employeeId;
        return this;
    }

    public TraceEntityTestBuilder withInitAt(String initAt) {
        this.initAt = initAt;
        return this;
    }

    public TraceEntityTestBuilder withEndAt(String endAt) {
        this.endAt = endAt;
        return this;
    }

    public TraceEntityTestBuilder withHistory(List<StatusChangeEntity> history) {
        this.history = history;
        return this;
    }

    public TraceEntity build() {
        TraceEntity entity = new TraceEntity();
        entity.setOrderId(orderId);
        entity.setRestaurantId(restaurantId);
        entity.setClientId(clientId);
        entity.setOwnerId(ownerId);
        entity.setEmployeeId(employeeId);
        entity.setInitAt(initAt);
        entity.setEndAt(endAt);
        // mutable copy, null only if a test sets it that way
        entity.setHistory(history == null ? null : new ArrayList<>(history));
        return entity;
    }
}
