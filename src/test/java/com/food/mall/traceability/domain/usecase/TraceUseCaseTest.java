package com.food.mall.traceability.domain.usecase;

import com.food.mall.traceability.domain.commonutil.DateUtil;
import com.food.mall.traceability.domain.model.StatusChangeModel;
import com.food.mall.traceability.domain.model.TraceModel;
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
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TraceUseCaseTest {

    private static final Long RESTAURANT_ID = 3L;
    private static final Long CLIENT_ID = 12L;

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

    @Test
    void queryWindowShouldBe24Hours() {
        assertEquals(TraceUseCase.QUERY_WINDOW, Duration.ofHours(24));
    }
}
