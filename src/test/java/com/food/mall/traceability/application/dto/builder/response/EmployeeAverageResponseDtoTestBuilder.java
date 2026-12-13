package com.food.mall.traceability.application.dto.builder.response;

import com.food.mall.traceability.application.dto.response.DurationResponseDto;
import com.food.mall.traceability.application.dto.response.EmployeeAverageResponseDto;
import com.food.mall.traceability.domain.model.builder.EmployeeAverageModelTestBuilder;

// same values as EmployeeAverageModelTestBuilder: one order of 40 minutes
public class EmployeeAverageResponseDtoTestBuilder {

    private Long employeeId = EmployeeAverageModelTestBuilder.EMPLOYEE_ID;
    private int finishedOrders = 1;
    private DurationResponseDto averageDuration = new DurationResponseDto(40, 0);

    private EmployeeAverageResponseDtoTestBuilder() {
    }

    // Employee with one order that went through READY
    public static EmployeeAverageResponseDtoTestBuilder anEmployeeAverageResponse() {
        return new EmployeeAverageResponseDtoTestBuilder();
    }

    // Employee without orders that went through READY: no average
    public static EmployeeAverageResponseDtoTestBuilder anEmployeeWithoutAverageResponse() {
        return anEmployeeAverageResponse().withFinishedOrders(0).withAverageDuration(null);
    }

    public EmployeeAverageResponseDtoTestBuilder withFinishedOrders(int finishedOrders) {
        this.finishedOrders = finishedOrders;
        return this;
    }

    public EmployeeAverageResponseDtoTestBuilder withAverageDuration(DurationResponseDto averageDuration) {
        this.averageDuration = averageDuration;
        return this;
    }

    public EmployeeAverageResponseDtoTestBuilder withEmployeeId(Long employeeId) {
        this.employeeId = employeeId;
        return this;
    }

    public EmployeeAverageResponseDto build() {
        return new EmployeeAverageResponseDto(employeeId, finishedOrders, averageDuration);
    }
}
