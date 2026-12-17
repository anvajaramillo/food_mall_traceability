package com.food.mall.traceability.domain.usecase;

import com.food.mall.traceability.domain.api.ITraceServicePort;
import com.food.mall.traceability.domain.commonutil.DateUtil;
import com.food.mall.traceability.domain.model.EmployeeAverageModel;
import com.food.mall.traceability.domain.model.OrderDurationModel;
import com.food.mall.traceability.domain.model.StatusChangeModel;
import com.food.mall.traceability.domain.model.TraceModel;
import com.food.mall.traceability.domain.model.builder.OrderDurationModelBuilder;
import com.food.mall.traceability.domain.spi.persistence.ITracePersistencePort;
import com.food.mall.traceability.domain.spi.security.IAuthenticatedUserPort;

import java.time.Duration;
import java.time.ZonedDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

public class TraceUseCase implements ITraceServicePort {

    // the queries only look at the orders created in this window
    public static final Duration QUERY_WINDOW = Duration.ofHours(24);
    // only the orders that reached this status (at any point of their history) have a duration
    public static final String READY_STATUS = "LISTO";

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
        // initAt and endAt come from food_mall_square; the date of the status change is set here,
        // with the clock of this service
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

    @Override
    public List<OrderDurationModel> getOrderDurations(Long restaurantId) {
        ZonedDateTime now = dateUtil.now();
        return tracePersistence.getRestaurantTraces(restaurantId, now.minus(QUERY_WINDOW), now).stream()
                .filter(TraceUseCase::reachedReady)
                .map(OrderDurationModelBuilder::aOrderDurationModel)
                .toList();
    }

    @Override
    public EmployeeAverageModel getEmployeeAverage(Long restaurantId, Long employeeId) {
        ZonedDateTime now = dateUtil.now();
        // only the orders that reached READY count
        List<Duration> durations = tracePersistence
                .getEmployeeTraces(restaurantId, employeeId, now.minus(QUERY_WINDOW), now).stream()
                .filter(TraceUseCase::reachedReady)
                .map(OrderDurationModelBuilder::durationOf)
                .filter(Objects::nonNull)
                .toList();
        return new EmployeeAverageModel(employeeId, durations.size(), average(durations));
    }

    @Override
    public List<EmployeeAverageModel> getEmployeeRankingAverage(Long restaurantId) {
        ZonedDateTime now = dateUtil.now();
        List<TraceModel> restaurantTraces = tracePersistence.getRestaurantTraces(restaurantId, now.minus(QUERY_WINDOW), now);
        return restaurantTraces.stream()
                .filter(traceModel -> traceModel.getEmployeeId() != null)
                .map(trace -> getEmployeeAverage(trace.getRestaurantId(), trace.getEmployeeId()))
                .sorted(Comparator.comparing(EmployeeAverageModel::getAverageDuration))
                .toList();
    }

    // average in whole seconds; null when there is nothing to average
    private Duration average(List<Duration> durations) {
        if (durations.isEmpty()) {
            return null;
        }
        long totalSeconds = durations.stream().mapToLong(Duration::toSeconds).sum();
        return Duration.ofSeconds(totalSeconds / durations.size());
    }

    // READY anywhere in the history, not only as the last status (e.g. READY -> DELIVERED)
    private static boolean reachedReady(TraceModel trace) {
        List<StatusChangeModel> history = trace.getHistory();
        boolean hasReady = history != null && history.stream().anyMatch(change -> READY_STATUS.equals(change.status()));
        return hasReady && trace.getEndAt() != null;
    }
}
