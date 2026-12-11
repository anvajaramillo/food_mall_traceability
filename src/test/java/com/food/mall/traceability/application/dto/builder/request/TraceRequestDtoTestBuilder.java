package com.food.mall.traceability.application.dto.builder.request;

import com.food.mall.traceability.application.dto.request.TraceRequestDto;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;

public class TraceRequestDtoTestBuilder {

    public static final ZoneId ZONE_ID = ZoneId.of("America/Bogota");
    public static final ZonedDateTime INIT_AT = ZonedDateTime.of(2026, 12, 11, 15, 0, 0, 0, ZONE_ID);
    public static final ZonedDateTime END_AT = ZonedDateTime.of(2026, 12, 11, 15, 40, 0, 0, ZONE_ID);
    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSSSSSSSSXXX'['VV']'");

    private Long orderId = 1L;
    private Long restaurantId = 3L;
    private Long clientId = 12L;
    private Long ownerId = 2L;
    private Long employeeId = null;
    private String status = "PENDING";
    private ZonedDateTime initAt = INIT_AT;
    private ZonedDateTime endAt = null;

    private TraceRequestDtoTestBuilder() {
    }

    // Valid request for the first status of an order
    public static TraceRequestDtoTestBuilder aTraceRequest() {
        return new TraceRequestDtoTestBuilder();
    }

    // Valid request when an employee takes the order
    public static TraceRequestDtoTestBuilder anInPreparationRequest() {
        return aTraceRequest().withEmployeeId(7L).withStatus("IN_PREPARATION");
    }

    // Valid request when the order is delivered: chef and end date
    public static TraceRequestDtoTestBuilder aDeliveredRequest() {
        return anInPreparationRequest().withStatus("DELIVERED").withEndAt(END_AT);
    }

    public TraceRequestDtoTestBuilder withOrderId(Long orderId) {
        this.orderId = orderId;
        return this;
    }

    public TraceRequestDtoTestBuilder withRestaurantId(Long restaurantId) {
        this.restaurantId = restaurantId;
        return this;
    }

    public TraceRequestDtoTestBuilder withClientId(Long clientId) {
        this.clientId = clientId;
        return this;
    }

    public TraceRequestDtoTestBuilder withOwnerId(Long ownerId) {
        this.ownerId = ownerId;
        return this;
    }

    public TraceRequestDtoTestBuilder withEmployeeId(Long employeeId) {
        this.employeeId = employeeId;
        return this;
    }

    public TraceRequestDtoTestBuilder withStatus(String status) {
        this.status = status;
        return this;
    }

    public TraceRequestDtoTestBuilder withInitAt(ZonedDateTime initAt) {
        this.initAt = initAt;
        return this;
    }

    public TraceRequestDtoTestBuilder withEndAt(ZonedDateTime endAt) {
        this.endAt = endAt;
        return this;
    }

    public TraceRequestDto build() {
        return new TraceRequestDto(orderId, restaurantId, clientId, ownerId, employeeId, status, initAt, endAt);
    }

    // Every field is sent, with null when it has no value, as food_mall_square does
    public String toJson() {
        return "{"
                + "\"orderId\": " + orderId + ", "
                + "\"restaurantId\": " + restaurantId + ", "
                + "\"clientId\": " + clientId + ", "
                + "\"ownerId\": " + ownerId + ", "
                + "\"employeeId\": " + employeeId + ", "
                + "\"status\": " + quote(status) + ", "
                + "\"initAt\": " + quote(initAt == null ? null : initAt.format(DATE_FORMATTER)) + ", "
                + "\"endAt\": " + quote(endAt == null ? null : endAt.format(DATE_FORMATTER))
                + "}";
    }

    private static String quote(String value) {
        return value == null ? "null" : "\"" + value + "\"";
    }
}