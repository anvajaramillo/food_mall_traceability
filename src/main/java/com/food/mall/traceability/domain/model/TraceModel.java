package com.food.mall.traceability.domain.model;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.time.ZonedDateTime;
import java.util.List;

@Getter
@Setter
@Builder
public class TraceModel {
    private Long orderId;
    private Long restaurantId;
    private Long clientId;
    private Long ownerId;
    private Long employeeId;
    private ZonedDateTime initAt;
    private ZonedDateTime endAt;
    private List<StatusChangeModel> history;
}