package com.food.mall.traceability.domain.api;

import com.food.mall.traceability.domain.model.TraceModel;

import java.util.List;

public interface ITraceServicePort {

    void saveStatusChange(TraceModel trace, String status);

    List<TraceModel> getClientTraces(Long restaurantId);
}