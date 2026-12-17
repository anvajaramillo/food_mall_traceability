package com.food.mall.traceability.domain.usecase;

import com.food.mall.traceability.domain.commonutil.DateUtil;
import com.food.mall.traceability.domain.model.EmployeeAverageModel;
import com.food.mall.traceability.domain.model.OrderDurationModel;
import com.food.mall.traceability.domain.model.StatusChangeModel;
import com.food.mall.traceability.domain.model.TraceModel;
import com.food.mall.traceability.domain.model.builder.EmployeeAverageModelTestBuilder;
import com.food.mall.traceability.domain.model.builder.OrderDurationModelTestBuilder;
import com.food.mall.traceability.domain.model.builder.StatusChangeModelTestBuilder;
import com.food.mall.traceability.domain.model.builder.TraceModelTestBuilder;
import com.food.mall.traceability.domain.spi.persistence.ITracePersistencePort;
import com.food.mall.traceability.domain.spi.security.IAuthenticatedUserPort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.time.ZonedDateTime;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TraceUseCaseTest {

    private static final Long RESTAURANT_ID = 3L;
    private static final Long OTHER_EMPLOYEE_ID = 8L;
    private static final Long CLIENT_ID = 12L;
    private static final Long EMPLOYEE_ID = EmployeeAverageModelTestBuilder.EMPLOYEE_ID;
    private static final String DELIVERED = "DELIVERED";
    private static final String CANCELLED = "CANCELLED";
    private static final ZonedDateTime NOW = StatusChangeModelTestBuilder.DATE_TIME;

    @Mock
    private ITracePersistencePort tracePersistence;
    @Mock
    private IAuthenticatedUserPort authenticatedUser;
    @Mock
    private DateUtil dateUtil;
    @InjectMocks
    private TraceUseCase traceUseCase;

    @Captor
    private ArgumentCaptor<TraceModel> traceCaptor;
    @Captor
    private ArgumentCaptor<StatusChangeModel> statusChangeCaptor;

    @Test
    void saveStatusChangeShouldSaveTheTraceThatArrives() {
        TraceModel trace = TraceModelTestBuilder.aTrace().build();
        TraceModel expected = TraceModelTestBuilder.aTrace().build();
        when(dateUtil.now()).thenReturn(StatusChangeModelTestBuilder.DATE_TIME);

        traceUseCase.saveStatusChange(trace, StatusChangeModelTestBuilder.STATUS);

        verify(tracePersistence).saveTrace(traceCaptor.capture(), any(StatusChangeModel.class));
        // same object, without changes (initAt and endAt come from food_mall_square)
        assertSame(trace, traceCaptor.getValue());
        assertThat(traceCaptor.getValue()).usingRecursiveComparison().isEqualTo(expected);
    }

    @ParameterizedTest
    @ValueSource(strings = {"PENDING", "IN_PREPARATION", "READY", "DELIVERED", "CANCELLED"})
    void saveStatusChangeShouldSaveTheStatusWithTheCurrentDate(String status) {
        StatusChangeModel expected = StatusChangeModelTestBuilder.aStatusChange().withStatus(status).build();
        when(dateUtil.now()).thenReturn(StatusChangeModelTestBuilder.DATE_TIME);

        traceUseCase.saveStatusChange(TraceModelTestBuilder.aTrace().build(), status);

        verify(tracePersistence).saveTrace(any(TraceModel.class), statusChangeCaptor.capture());
        // the date of the status change is set by this service, not by food_mall_square
        assertThat(statusChangeCaptor.getValue()).usingRecursiveComparison().isEqualTo(expected);
    }

    @Test
    void saveStatusChangeShouldAskTheDateOnlyOnce() {
        when(dateUtil.now()).thenReturn(StatusChangeModelTestBuilder.DATE_TIME);

        traceUseCase.saveStatusChange(TraceModelTestBuilder.aTrace().build(), StatusChangeModelTestBuilder.STATUS);

        verify(dateUtil).now();
    }

    @Test
    void saveStatusChangeShouldPropagateTheErrorWhenThePersistenceFails() {
        TraceModel trace = TraceModelTestBuilder.aTrace().build();
        RuntimeException persistenceError = new RuntimeException("No se pudo guardar la trazabilidad del pedido");
        when(dateUtil.now()).thenReturn(StatusChangeModelTestBuilder.DATE_TIME);
        doThrow(persistenceError).when(tracePersistence).saveTrace(any(TraceModel.class), any(StatusChangeModel.class));

        RuntimeException exception = assertThrows(RuntimeException.class,
                () -> traceUseCase.saveStatusChange(trace, StatusChangeModelTestBuilder.STATUS));

        // the use case does not hide the error: the advisor turns it into 503
        assertSame(persistenceError, exception);
    }

    // ---------- getClientTraces ----------

    @Test
    void getClientTracesShouldSearchTheTracesOfTheAuthenticatedClientInTheLast24Hours() {
        ZonedDateTime now = StatusChangeModelTestBuilder.DATE_TIME;
        when(authenticatedUser.getAuthenticatedUserId()).thenReturn(CLIENT_ID);
        when(dateUtil.now()).thenReturn(now);

        traceUseCase.getClientTraces(RESTAURANT_ID);

        // the client comes from the token, never from the request
        verify(tracePersistence).getClientTraces(RESTAURANT_ID, CLIENT_ID, now.minusHours(24), now);
    }

    @Test
    void getClientTracesShouldReturnTheTracesOfThePersistence() {
        List<TraceModel> traces = List.of(TraceModelTestBuilder.aTrace().build());
        when(authenticatedUser.getAuthenticatedUserId()).thenReturn(CLIENT_ID);
        when(dateUtil.now()).thenReturn(StatusChangeModelTestBuilder.DATE_TIME);
        when(tracePersistence.getClientTraces(eq(RESTAURANT_ID), eq(CLIENT_ID), any(ZonedDateTime.class),
                any(ZonedDateTime.class))).thenReturn(traces);

        List<TraceModel> result = traceUseCase.getClientTraces(RESTAURANT_ID);

        assertSame(traces, result);
    }

    @Test
    void getClientTracesShouldPropagateTheErrorWhenThePersistenceFails() {
        RuntimeException persistenceError = new RuntimeException("No se pudo consultar la trazabilidad de los pedidos");
        when(authenticatedUser.getAuthenticatedUserId()).thenReturn(CLIENT_ID);
        when(dateUtil.now()).thenReturn(StatusChangeModelTestBuilder.DATE_TIME);
        when(tracePersistence.getClientTraces(any(), any(), any(), any())).thenThrow(persistenceError);

        RuntimeException exception = assertThrows(RuntimeException.class,
                () -> traceUseCase.getClientTraces(RESTAURANT_ID));

        assertSame(persistenceError, exception);
    }

    // ---------- getOrderDurations ----------

    // Persistence returns the given traces for the restaurant
    private void restaurantHas(TraceModel... traces) {
        when(dateUtil.now()).thenReturn(NOW);
        when(tracePersistence.getRestaurantTraces(eq(RESTAURANT_ID), any(ZonedDateTime.class),
                any(ZonedDateTime.class))).thenReturn(List.of(traces));
    }

    // Trace with the given history (statuses in order) and the end date of aReadyTrace
    private static TraceModel traceWith(Long orderId, String... statuses) {
        List<StatusChangeModel> history = Arrays.stream(statuses)
                .map(status -> StatusChangeModelTestBuilder.aStatusChange().withStatus(status).build())
                .toList();
        return TraceModelTestBuilder.aReadyTrace().withOrderId(orderId).withHistory(history).build();
    }

    @Test
    void getOrderDurationsShouldSearchTheRestaurantTracesInTheLast24Hours() {
        restaurantHas();

        traceUseCase.getOrderDurations(RESTAURANT_ID);

        verify(tracePersistence).getRestaurantTraces(RESTAURANT_ID, NOW.minus(TraceUseCase.QUERY_WINDOW), NOW);
    }

    @Test
    void getOrderDurationsShouldReturnTheDurationOfTheOrdersThatWentThroughReady() {
        restaurantHas(TraceModelTestBuilder.aReadyTrace().build());
        List<OrderDurationModel> expected = List.of(OrderDurationModelTestBuilder.anOrderDuration().build());

        List<OrderDurationModel> result = traceUseCase.getOrderDurations(RESTAURANT_ID);

        assertThat(result).usingRecursiveComparison().isEqualTo(expected);
    }

    @Test
    void getOrderDurationsShouldCountReadyEvenWhenItIsNotTheLastStatus() {
        // READY -> DELIVERED: it went through READY, the current status is DELIVERED
        restaurantHas(traceWith(1L, StatusChangeModelTestBuilder.STATUS, TraceUseCase.READY_STATUS, DELIVERED));
        List<OrderDurationModel> expected = List.of(
                OrderDurationModelTestBuilder.anOrderDuration().withStatus(DELIVERED).build());

        List<OrderDurationModel> result = traceUseCase.getOrderDurations(RESTAURANT_ID);

        assertThat(result).usingRecursiveComparison().isEqualTo(expected);
    }

    @Test
    void getOrderDurationsShouldLeaveOutTheOrdersThatDidNotGoThroughReady() {
        restaurantHas(
                // in progress: no READY and no endAt
                TraceModelTestBuilder.anInPreparationTrace().withOrderId(2L).build(),
                // cancelled before READY: it may have endAt, but no READY
                traceWith(3L, StatusChangeModelTestBuilder.STATUS, CANCELLED),
                //should keep only this
                TraceModelTestBuilder.aReadyTrace().build());
        List<OrderDurationModel> expected = List.of(OrderDurationModelTestBuilder.anOrderDuration().build());

        List<OrderDurationModel> result = traceUseCase.getOrderDurations(RESTAURANT_ID);

        assertThat(result).usingRecursiveComparison().isEqualTo(expected);
    }

    @Test
    void getOrderDurationsShouldLeaveOutTheOrdersWithReadyButWithoutEndAt() {
        // food_mall_square did not send endAt: there is nothing to measure
        restaurantHas(TraceModelTestBuilder.aReadyTrace().withEndAt(null).build());

        assertTrue(traceUseCase.getOrderDurations(RESTAURANT_ID).isEmpty());
    }

    @Test
    void getOrderDurationsShouldLeaveOutTheOrdersWithoutHistory() {
        restaurantHas(TraceModelTestBuilder.aReadyTrace().withHistory(null).build());

        assertTrue(traceUseCase.getOrderDurations(RESTAURANT_ID).isEmpty());
    }

    @Test
    void getOrderDurationsShouldKeepTheOrderOfThePersistence() {
        // the index already returns the newest first
        restaurantHas(
                TraceModelTestBuilder.aReadyTrace().withOrderId(5L).build(),
                TraceModelTestBuilder.aReadyTrace().withOrderId(4L).build());
        List<OrderDurationModel> expected = List.of(
                OrderDurationModelTestBuilder.anOrderDuration().withOrderId(5L).build(),
                OrderDurationModelTestBuilder.anOrderDuration().withOrderId(4L).build());

        List<OrderDurationModel> result = traceUseCase.getOrderDurations(RESTAURANT_ID);

        assertThat(result).usingRecursiveComparison().isEqualTo(expected);
    }

    @Test
    void getOrderDurationsShouldReturnAnEmptyListWhenTheRestaurantHasNoOrders() {
        restaurantHas();

        assertTrue(traceUseCase.getOrderDurations(RESTAURANT_ID).isEmpty());
    }

    @Test
    void getOrderDurationsShouldPropagateTheErrorWhenTheDatabaseGetFails() {
        RuntimeException persistenceError = new RuntimeException("No se pudo consultar la trazabilidad de los pedidos");
        when(dateUtil.now()).thenReturn(NOW);
        when(tracePersistence.getRestaurantTraces(any(), any(), any())).thenThrow(persistenceError);

        RuntimeException exception = assertThrows(RuntimeException.class,
                () -> traceUseCase.getOrderDurations(RESTAURANT_ID));

        assertSame(persistenceError, exception);
    }

    // ---------- getEmployeeAverage ----------

    // Persistence returns the given traces for the employee
    private void employeeHas(TraceModel... traces) {
        when(dateUtil.now()).thenReturn(NOW);
        when(tracePersistence.getEmployeeTraces(eq(RESTAURANT_ID), eq(EMPLOYEE_ID), any(ZonedDateTime.class),
                any(ZonedDateTime.class))).thenReturn(List.of(traces));
    }

    // Ready trace that took the given time
    private static TraceModel readyTraceOf(Duration duration) {
        return TraceModelTestBuilder.aReadyTrace().withEndAt(TraceModelTestBuilder.INIT_AT.plus(duration)).build();
    }

    @Test
    void getEmployeeAverageShouldSearchTheEmployeeTracesInTheLast24Hours() {
        employeeHas();

        traceUseCase.getEmployeeAverage(RESTAURANT_ID, EMPLOYEE_ID);

        verify(tracePersistence).getEmployeeTraces(RESTAURANT_ID, EMPLOYEE_ID, NOW.minus(TraceUseCase.QUERY_WINDOW), NOW);
    }

    @Test
    void getEmployeeAverageShouldReturnTheDurationWhenThereIsOneOrder() {
        employeeHas(TraceModelTestBuilder.aReadyTrace().build());
        EmployeeAverageModel expected = EmployeeAverageModelTestBuilder.anEmployeeAverage().build();

        EmployeeAverageModel result = traceUseCase.getEmployeeAverage(RESTAURANT_ID, EMPLOYEE_ID);

        assertThat(result).usingRecursiveComparison().isEqualTo(expected);
    }

    @Test
    void getEmployeeAverageShouldAverageTheOrdersThatWentThroughReady() {
        // (40 min + 1 min 2 s) / 2
        // 2462 s / 2 = 1231 s = 20 min 31 s
        employeeHas(readyTraceOf(Duration.ofMinutes(40)), readyTraceOf(Duration.ofSeconds(62)));
        EmployeeAverageModel expected = EmployeeAverageModelTestBuilder.anEmployeeAverage()
                .withFinishedOrders(2)
                .withAverageDuration(Duration.ofSeconds(1231))
                .build();

        EmployeeAverageModel result = traceUseCase.getEmployeeAverage(RESTAURANT_ID, EMPLOYEE_ID);

        assertThat(result).usingRecursiveComparison().isEqualTo(expected);
    }

    @Test
    void getEmployeeAverageShouldDropTheFractionOfSecondOfTheAverage() {
        // (1 s + 2 s) / 2 = 1.5 s -> 1 s
        employeeHas(readyTraceOf(Duration.ofSeconds(1)), readyTraceOf(Duration.ofSeconds(2)));
        EmployeeAverageModel expected = EmployeeAverageModelTestBuilder.anEmployeeAverage()
                .withFinishedOrders(2)
                .withAverageDuration(Duration.ofSeconds(1))
                .build();

        EmployeeAverageModel result = traceUseCase.getEmployeeAverage(RESTAURANT_ID, EMPLOYEE_ID);

        assertThat(result).usingRecursiveComparison().isEqualTo(expected);
    }

    @Test
    void getEmployeeAverageShouldOnlyCountTheOrdersThatWentThroughReadyAndHasEntAt() {
        employeeHas(
                TraceModelTestBuilder.anInPreparationTrace().withOrderId(2L).build(),
                traceWith(3L, StatusChangeModelTestBuilder.STATUS, CANCELLED),
                TraceModelTestBuilder.aReadyTrace().withEndAt(null).build(),
                //only should take into account this
                TraceModelTestBuilder.aReadyTrace().build());
        EmployeeAverageModel expected = EmployeeAverageModelTestBuilder.anEmployeeAverage().build();

        EmployeeAverageModel result = traceUseCase.getEmployeeAverage(RESTAURANT_ID, EMPLOYEE_ID);

        assertThat(result).usingRecursiveComparison().isEqualTo(expected);
    }

    @Test
    void getEmployeeAverageShouldReturnNoAverageWhenNoOrderWentThroughReady() {
        employeeHas(TraceModelTestBuilder.anInPreparationTrace().build());
        EmployeeAverageModel expected = EmployeeAverageModelTestBuilder.anEmployeeWithoutAverage().build();

        EmployeeAverageModel result = traceUseCase.getEmployeeAverage(RESTAURANT_ID, EMPLOYEE_ID);

        assertThat(result).usingRecursiveComparison().isEqualTo(expected);
    }

    @Test
    void getEmployeeAverageShouldReturnNoAverageWhenTheEmployeeHasNoOrders() {
        employeeHas();
        EmployeeAverageModel expected = EmployeeAverageModelTestBuilder.anEmployeeWithoutAverage().build();

        EmployeeAverageModel result = traceUseCase.getEmployeeAverage(RESTAURANT_ID, EMPLOYEE_ID);

        assertThat(result).usingRecursiveComparison().isEqualTo(expected);
    }

    @Test
    void getEmployeeAverageShouldPropagateTheErrorWhenTheGetDatabaseFails() {
        RuntimeException persistenceError = new RuntimeException("No se pudo consultar la trazabilidad de los pedidos");
        when(dateUtil.now()).thenReturn(NOW);
        when(tracePersistence.getEmployeeTraces(any(), any(), any(), any())).thenThrow(persistenceError);

        RuntimeException exception = assertThrows(RuntimeException.class,
                () -> traceUseCase.getEmployeeAverage(RESTAURANT_ID, EMPLOYEE_ID));

        assertSame(persistenceError, exception);
    }

    // ---------- getEmployeeRankingAverage ----------

    // Ready trace of the given employee that took the given time
    private static TraceModel readyTraceOf(Long employeeId, Duration duration) {
        return TraceModelTestBuilder.aReadyTrace()
                .withEmployeeId(employeeId)
                .withEndAt(TraceModelTestBuilder.INIT_AT.plus(duration))
                .build();
    }

    // Persistence returns the given traces for the employee of the restaurant
    private void employeeHas(Long employeeId, TraceModel... traces) {
        when(tracePersistence.getEmployeeTraces(eq(RESTAURANT_ID), eq(employeeId), any(ZonedDateTime.class),
                any(ZonedDateTime.class))).thenReturn(List.of(traces));
    }

    @Test
    void getEmployeeRankingAverageShouldPutTheFastestEmployeeFirst() {
        TraceModel employeeOrder = readyTraceOf(EMPLOYEE_ID, Duration.ofMinutes(40));
        TraceModel otherEmployeeOrder = readyTraceOf(OTHER_EMPLOYEE_ID, Duration.ofMinutes(30));
        restaurantHas(employeeOrder, otherEmployeeOrder);
        employeeHas(EMPLOYEE_ID, employeeOrder);
        employeeHas(OTHER_EMPLOYEE_ID, otherEmployeeOrder);
        List<EmployeeAverageModel> expected = List.of(
                EmployeeAverageModelTestBuilder.anEmployeeAverage()
                        .withEmployeeId(OTHER_EMPLOYEE_ID)
                        .withAverageDuration(Duration.ofMinutes(30))
                        .build(),
                EmployeeAverageModelTestBuilder.anEmployeeAverage().build());

        List<EmployeeAverageModel> result = traceUseCase.getEmployeeRankingAverage(RESTAURANT_ID);

        assertThat(result).usingRecursiveComparison().isEqualTo(expected);
    }

    @Test
    void getEmployeeRankingAverageShouldOnlyCountTheOrdersThatWentThroughReadyAndHaveEndAt() {
        TraceModel restaurantOrder = TraceModelTestBuilder.aReadyTrace().build();
        restaurantHas(restaurantOrder);
        employeeHas(EMPLOYEE_ID,
                traceWith(2L, StatusChangeModelTestBuilder.STATUS, CANCELLED),
                TraceModelTestBuilder.aReadyTrace().withOrderId(3L).withEndAt(null).build(),
                // only this one counts
                restaurantOrder);
        List<EmployeeAverageModel> expected = List.of(EmployeeAverageModelTestBuilder.anEmployeeAverage().build());

        List<EmployeeAverageModel> result = traceUseCase.getEmployeeRankingAverage(RESTAURANT_ID);

        assertThat(result).usingRecursiveComparison().isEqualTo(expected);
    }

    @Test
    void getEmployeeRankingAverageShouldLeaveOutTheOrdersWithoutEmployee() {
        // PENDING orders were not taken by a chef yet
        TraceModel employeeOrder = readyTraceOf(EMPLOYEE_ID, Duration.ofMinutes(40));
        restaurantHas(TraceModelTestBuilder.aTrace().withOrderId(2L).build(), employeeOrder);
        employeeHas(EMPLOYEE_ID, employeeOrder);
        List<EmployeeAverageModel> expected = List.of(EmployeeAverageModelTestBuilder.anEmployeeAverage().build());

        List<EmployeeAverageModel> result = traceUseCase.getEmployeeRankingAverage(RESTAURANT_ID);

        assertThat(result).usingRecursiveComparison().isEqualTo(expected);
        verify(tracePersistence, never()).getEmployeeTraces(any(), isNull(), any(), any());
    }

    @Test
    void getEmployeeRankingAverageShouldReturnAnEmptyListWhenNoOrderHasEmployee() {
        restaurantHas(TraceModelTestBuilder.aTrace().build());

        assertTrue(traceUseCase.getEmployeeRankingAverage(RESTAURANT_ID).isEmpty());
        verify(tracePersistence, never()).getEmployeeTraces(any(), any(), any(), any());
    }

    @Test
    void getEmployeeRankingAverageShouldReturnAnEmptyListWhenTheRestaurantHasNoOrders() {
        restaurantHas();

        assertTrue(traceUseCase.getEmployeeRankingAverage(RESTAURANT_ID).isEmpty());
        verify(tracePersistence, never()).getEmployeeTraces(any(), any(), any(), any());
    }

    @Test
    void getEmployeeRankingAverageShouldPropagateTheErrorWhenTheRestaurantGetFails() {
        RuntimeException persistenceError = new RuntimeException("No se pudo consultar la trazabilidad de los pedidos");
        when(dateUtil.now()).thenReturn(NOW);
        when(tracePersistence.getRestaurantTraces(any(), any(), any())).thenThrow(persistenceError);

        RuntimeException exception = assertThrows(RuntimeException.class,
                () -> traceUseCase.getEmployeeRankingAverage(RESTAURANT_ID));

        assertSame(persistenceError, exception);
    }

    @Test
    void getEmployeeRankingAverageShouldPropagateTheErrorWhenTheEmployeeGetFails() {
        RuntimeException persistenceError = new RuntimeException("No se pudo consultar la trazabilidad de los pedidos");
        restaurantHas(TraceModelTestBuilder.aReadyTrace().build());
        when(tracePersistence.getEmployeeTraces(any(), any(), any(), any())).thenThrow(persistenceError);

        RuntimeException exception = assertThrows(RuntimeException.class,
                () -> traceUseCase.getEmployeeRankingAverage(RESTAURANT_ID));

        assertSame(persistenceError, exception);
    }

    @Test
    void queryWindowShouldBe24Hours() {
        assertEquals(TraceUseCase.QUERY_WINDOW, Duration.ofHours(24));
    }
}
