package com.food.mall.traceability.application.handler;

import com.food.mall.traceability.application.dto.request.TraceRequestDto;
import com.food.mall.traceability.application.dto.response.EmployeeAverageResponseDto;
import com.food.mall.traceability.application.dto.response.OrderDurationResponseDto;
import com.food.mall.traceability.application.dto.response.TraceResponseDto;

import java.util.List;

public interface ITraceHandler {

    void saveStatusChange(TraceRequestDto trace);

    List<TraceResponseDto> getClientTraces(Long restaurantId);

    List<OrderDurationResponseDto> getOrderDurations(Long restaurantId);

    EmployeeAverageResponseDto getEmployeeAverage(Long restaurantId, Long employeeId);

    List<EmployeeAverageResponseDto> getEmployeeRankingAverage(Long restaurantId);
}