package com.food.mall.traceability.application.handler.impl;

import com.food.mall.traceability.application.dto.request.TraceRequestDto;
import com.food.mall.traceability.application.dto.response.TraceResponseDto;
import com.food.mall.traceability.application.handler.ITraceHandler;
import com.food.mall.traceability.application.mapper.ITraceDtoMapper;
import com.food.mall.traceability.domain.api.ITraceServicePort;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@AllArgsConstructor
public class TraceHandler implements ITraceHandler {

    private final ITraceServicePort traceService;
    private final ITraceDtoMapper traceDtoMapper;

    @Override
    public void saveStatusChange(TraceRequestDto trace) {
        traceService.saveStatusChange(traceDtoMapper.toModel(trace), trace.status());
    }

    @Override
    public List<TraceResponseDto> getClientTraces(Long restaurantId) {
        return traceDtoMapper.toResponseList(traceService.getClientTraces(restaurantId));
    }
}
