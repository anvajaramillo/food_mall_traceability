package com.food.mall.traceability.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.time.Duration;

// average time (initAt -> endAt) of the employee orders that reached READY
@Getter
@Setter
@Builder
@AllArgsConstructor
public class EmployeeAverageModel {

    private Long employeeId;
    // orders that reached READY, used for the average
    private int finishedOrders;
    // null when no order of the employee reached READY in the window
    private Duration averageDuration;
}
