package com.food.mall.traceability.application.handler;

import com.food.mall.traceability.application.dto.request.TraceRequestDto;

public interface ITraceHandler {

    void saveStatusChange(TraceRequestDto trace);
}