package com.food.mall.traceability.domain.api;

import com.food.mall.traceability.domain.model.TraceModel;

public interface ITraceServicePort {

    void saveStatusChange(TraceModel trace, String status);
}