package com.food.mall.traceability.domain.usecase;

import com.food.mall.traceability.domain.api.ITraceServicePort;
import com.food.mall.traceability.domain.commonutil.DateUtil;
import com.food.mall.traceability.domain.model.StatusChangeModel;
import com.food.mall.traceability.domain.model.TraceModel;
import com.food.mall.traceability.domain.spi.persistence.ITracePersistencePort;

public class TraceUseCase implements ITraceServicePort {

    private final ITracePersistencePort tracePersistence;
    private final DateUtil dateUtil;

    public TraceUseCase(ITracePersistencePort tracePersistence, DateUtil dateUtil) {
        this.tracePersistence = tracePersistence;
        this.dateUtil = dateUtil;
    }

    @Override
    public void saveStatusChange(TraceModel trace, String status) {
        StatusChangeModel statusChange = new StatusChangeModel(status, dateUtil.now());
        tracePersistence.saveTrace(trace, statusChange);
    }
}