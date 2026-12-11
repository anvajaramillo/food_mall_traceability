package com.food.mall.traceability.application.handler;

import com.food.mall.traceability.application.dto.builder.request.TraceRequestDtoTestBuilder;
import com.food.mall.traceability.application.dto.request.TraceRequestDto;
import com.food.mall.traceability.application.handler.impl.TraceHandler;
import com.food.mall.traceability.application.mapper.ITraceDtoMapper;
import com.food.mall.traceability.domain.api.ITraceServicePort;
import com.food.mall.traceability.domain.model.TraceModel;
import com.food.mall.traceability.domain.model.builder.TraceModelTestBuilder;
import com.food.mall.traceability.infrastructure.out.dynamodb.exception.TracePersistenceException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TraceHandlerTest {

    private static final String PERSISTENCE_ERROR_MESSAGE = "No se pudo guardar la trazabilidad del pedido";

    @Mock
    private ITraceServicePort traceService;
    @Mock
    private ITraceDtoMapper traceDtoMapper;
    @InjectMocks
    private TraceHandler traceHandler;

    private static final TraceRequestDto request = TraceRequestDtoTestBuilder.aTraceRequest().build();
    private static final TraceModel mappedTrace = TraceModelTestBuilder.aTrace().withHistory(null).build();

    @Test
    void saveStatusChangeShouldMapTheRequestAndPassTheModelWithItsStatusToTheService() {
        when(traceDtoMapper.toModel(request)).thenReturn(mappedTrace);

        traceHandler.saveStatusChange(request);

        InOrder order = inOrder(traceDtoMapper, traceService);
        order.verify(traceDtoMapper).toModel(request);
        order.verify(traceService).saveStatusChange(mappedTrace, request.status());
    }

    @ParameterizedTest
    @ValueSource(strings = {"PENDING", "IN_PREPARATION", "READY", "DELIVERED", "CANCELLED"})
    void saveStatusChangeShouldPassTheStatusOfTheRequestAsItArrives(String status) {
        TraceRequestDto requestWithStatus = TraceRequestDtoTestBuilder.aTraceRequest().withStatus(status).build();
        when(traceDtoMapper.toModel(requestWithStatus)).thenReturn(mappedTrace);

        traceHandler.saveStatusChange(requestWithStatus);

        verify(traceService).saveStatusChange(mappedTrace, status);
    }

    @Test
    void saveStatusChangeShouldPropagateTheExceptionOfTheService() {
        TracePersistenceException persistenceError =
                new TracePersistenceException(PERSISTENCE_ERROR_MESSAGE, new RuntimeException("aws"));
        when(traceDtoMapper.toModel(any())).thenReturn(mappedTrace);
        doThrow(persistenceError).when(traceService).saveStatusChange(any(), anyString());

        TracePersistenceException thrown = assertThrows(TracePersistenceException.class,
                () -> traceHandler.saveStatusChange(request));

        assertSame(persistenceError, thrown);
    }
}