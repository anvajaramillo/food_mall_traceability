package com.food.mall.traceability.domain.model.builder;

import com.food.mall.traceability.domain.model.StatusChangeModel;
import com.food.mall.traceability.domain.model.TraceModel;
import com.food.mall.traceability.domain.usecase.TraceUseCase;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;

public class TraceModelTestBuilder {

    public static final ZoneId ZONE_ID = ZoneId.of("America/Bogota");
    public static final ZonedDateTime INIT_AT = ZonedDateTime.of(2026, 12, 11, 15, 0, 0, 0, ZONE_ID);
    public static final ZonedDateTime END_AT = ZonedDateTime.of(2026, 12, 11, 15, 40, 0, 0, ZONE_ID);

    private Long orderId = 1L;
    private Long restaurantId = 3L;
    private Long clientId = 12L;
    private Long ownerId = 2L;
    private Long employeeId = null;
    private ZonedDateTime initAt = INIT_AT;
    private ZonedDateTime endAt = null;
    private List<StatusChangeModel> history = List.of(StatusChangeModelTestBuilder.aStatusChange().build());

    private TraceModelTestBuilder() {
    }

    // Trace as it arrives with the first status (PENDING): no chef, no end date, no history loaded
    public static TraceModelTestBuilder aTrace() {
        return new TraceModelTestBuilder();
    }

    // Trace of an order already taken by a chef
    public static TraceModelTestBuilder anInPreparationTrace() {
        return aTrace().withEmployeeId(7L);
    }

    // Trace of a delivered order as food_mall_square sends it: chef, endAt null (it only comes on READY)
    public static TraceModelTestBuilder aDeliveredTrace() {
        return anInPreparationTrace();
    }

    // Trace of a delivered order as it is read from DynamoDB: keeps the endAt saved when it went to READY
    public static TraceModelTestBuilder aStoredDeliveredTrace() {
        return aDeliveredTrace().withEndAt(END_AT);
    }

    // Trace of an order that went through READY: chef, end date and READY in its history,
    // so it has a duration of 40 minutes (INIT_AT -> END_AT)
    public static TraceModelTestBuilder aReadyTrace() {
        return aDeliveredTrace().withEndAt(END_AT)
                .withHistory(List.of(
                        StatusChangeModelTestBuilder.aStatusChange().build(),
                        StatusChangeModelTestBuilder.aStatusChange().withStatus(TraceUseCase.READY_STATUS).build()));
    }

    public TraceModelTestBuilder withOrderId(Long orderId) {
        this.orderId = orderId;
        return this;
    }

    public TraceModelTestBuilder withRestaurantId(Long restaurantId) {
        this.restaurantId = restaurantId;
        return this;
    }

    public TraceModelTestBuilder withClientId(Long clientId) {
        this.clientId = clientId;
        return this;
    }

    public TraceModelTestBuilder withOwnerId(Long ownerId) {
        this.ownerId = ownerId;
        return this;
    }

    public TraceModelTestBuilder withEmployeeId(Long employeeId) {
        this.employeeId = employeeId;
        return this;
    }

    public TraceModelTestBuilder withInitAt(ZonedDateTime initAt) {
        this.initAt = initAt;
        return this;
    }

    public TraceModelTestBuilder withEndAt(ZonedDateTime endAt) {
        this.endAt = endAt;
        return this;
    }

    public TraceModelTestBuilder withHistory(List<StatusChangeModel> history) {
        this.history = history;
        return this;
    }

    public TraceModel build() {
        return TraceModel.builder()
                .orderId(orderId)
                .restaurantId(restaurantId)
                .clientId(clientId)
                .ownerId(ownerId)
                .employeeId(employeeId)
                .initAt(initAt)
                .endAt(endAt)
                // mutable copy, null when the history was not loaded
                .history(history)
                .build();
    }
}