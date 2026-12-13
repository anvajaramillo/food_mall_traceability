package com.food.mall.traceability.domain.spi.persistence;

import com.food.mall.traceability.domain.model.StatusChangeModel;
import com.food.mall.traceability.domain.model.TraceModel;

import java.time.ZonedDateTime;
import java.util.List;

public interface ITracePersistencePort {

    void saveTrace(TraceModel trace, StatusChangeModel statusChange);

    List<TraceModel> getClientTraces(Long restaurantId, Long clientId, ZonedDateTime from, ZonedDateTime to);

    List<TraceModel> getRestaurantTraces(Long restaurantId, ZonedDateTime from, ZonedDateTime to);

    List<TraceModel> getEmployeeTraces(Long restaurantId, Long employeeId, ZonedDateTime from, ZonedDateTime to);
}