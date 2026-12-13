package com.food.mall.traceability.domain.model.builder;

import com.food.mall.traceability.domain.model.EmployeeAverageModel;

import java.time.Duration;

// same employee as TraceModelTestBuilder.aReadyTrace(), with one order of 40 minutes
public class EmployeeAverageModelTestBuilder {

    public static final Long EMPLOYEE_ID = 7L;

    private Long employeeId = EMPLOYEE_ID;
    private int finishedOrders = 1;
    private Duration averageDuration = OrderDurationModelTestBuilder.DURATION;

    private EmployeeAverageModelTestBuilder() {
    }

    // Employee with one order that went through READY
    public static EmployeeAverageModelTestBuilder anEmployeeAverage() {
        return new EmployeeAverageModelTestBuilder();
    }

    // Employee without orders that went through READY: no average
    public static EmployeeAverageModelTestBuilder anEmployeeWithoutAverage() {
        return anEmployeeAverage().withFinishedOrders(0).withAverageDuration(null);
    }

    public EmployeeAverageModelTestBuilder withEmployeeId(Long employeeId) {
        this.employeeId = employeeId;
        return this;
    }

    public EmployeeAverageModelTestBuilder withFinishedOrders(int finishedOrders) {
        this.finishedOrders = finishedOrders;
        return this;
    }

    public EmployeeAverageModelTestBuilder withAverageDuration(Duration averageDuration) {
        this.averageDuration = averageDuration;
        return this;
    }

    public EmployeeAverageModel build() {
        return EmployeeAverageModel.builder()
                .employeeId(employeeId)
                .finishedOrders(finishedOrders)
                .averageDuration(averageDuration)
                .build();
    }
}
