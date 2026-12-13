package com.food.mall.traceability.application.dto.response;

// averageDuration is null when no order of the employee reached READY in the last 24 hours
public record EmployeeAverageResponseDto(
        Long employeeId,
        int finishedOrders,
        DurationResponseDto averageDuration
) {
}
