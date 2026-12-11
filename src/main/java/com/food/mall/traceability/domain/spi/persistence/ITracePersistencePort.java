package com.food.mall.traceability.domain.spi.persistence;

import com.food.mall.traceability.domain.model.StatusChangeModel;
import com.food.mall.traceability.domain.model.TraceModel;

public interface ITracePersistencePort {

    // creates the trace if the order has none, otherwise updates it; statusChange is appended to the history
    void saveTrace(TraceModel trace, StatusChangeModel statusChange);
}