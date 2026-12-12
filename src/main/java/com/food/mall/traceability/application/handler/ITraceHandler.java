package com.food.mall.traceability.application.handler;

import com.food.mall.traceability.application.dto.request.TraceRequestDto;
import com.food.mall.traceability.application.dto.response.TraceResponseDto;

import java.util.List;

public interface ITraceHandler {

    void saveStatusChange(TraceRequestDto trace);

    List<TraceResponseDto> getClientTraces(Long restaurantId);
}