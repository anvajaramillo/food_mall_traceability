package com.food.mall.traceability.domain.usecase;

import com.food.mall.traceability.domain.api.ITraceServicePort;
import com.food.mall.traceability.domain.commonutil.DateUtil;
import com.food.mall.traceability.domain.model.StatusChangeModel;
import com.food.mall.traceability.domain.model.TraceModel;
import com.food.mall.traceability.domain.spi.persistence.ITracePersistencePort;
import com.food.mall.traceability.domain.spi.security.IAuthenticatedUserPort;

import java.time.Duration;
import java.time.ZonedDateTime;
import java.util.List;

public class TraceUseCase implements ITraceServicePort {

    // the queries only look at the orders created in this window
    public static final Duration QUERY_WINDOW = Duration.ofHours(24);

    private final ITracePersistencePort tracePersistence;
    private final IAuthenticatedUserPort authenticatedUser;
    private final DateUtil dateUtil;

    public TraceUseCase(ITracePersistencePort tracePersistence, IAuthenticatedUserPort authenticatedUser,
                        DateUtil dateUtil) {
        this.tracePersistence = tracePersistence;
        this.authenticatedUser = authenticatedUser;
        this.dateUtil = dateUtil;
    }

    @Override
    public void saveStatusChange(TraceModel trace, String status) {
        StatusChangeModel statusChange = new StatusChangeModel(status, dateUtil.now());
        tracePersistence.saveTrace(trace, statusChange);
    }

    @Override
    public List<TraceModel> getClientTraces(Long restaurantId) {
        // the client always comes from the token, so a client can only see their own orders
        Long clientId = authenticatedUser.getAuthenticatedUserId();
        ZonedDateTime now = dateUtil.now();
        return tracePersistence.getClientTraces(restaurantId, clientId, now.minus(QUERY_WINDOW), now);
    }
}
