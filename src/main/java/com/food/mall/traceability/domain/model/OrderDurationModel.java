package com.food.mall.traceability.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.time.Duration;
import java.time.ZonedDateTime;

// how long an order took from its creation (initAt) to its end (endAt)
@Getter
@Setter
@Builder
@AllArgsConstructor
public class OrderDurationModel {

    private Long orderId;
    private Long employeeId;
    private String status;
    private ZonedDateTime initAt;
    private ZonedDateTime endAt;
    private Duration duration;
}
