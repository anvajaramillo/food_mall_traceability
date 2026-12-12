package com.food.mall.traceability.application.handler;

import com.food.mall.traceability.application.dto.builder.request.TraceRequestDtoTestBuilder;
import com.food.mall.traceability.application.dto.builder.response.TraceResponseDtoTestBuilder;
import com.food.mall.traceability.application.dto.request.TraceRequestDto;
import com.food.mall.traceability.application.dto.response.TraceResponseDto;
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
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TraceHandlerTest {

    private static final String SAVE_ERROR_MESSAGE = "No se pudo guardar la trazabilidad del pedido";
    private static final Long RESTAURANT_ID = 3L;

    @Mock
    private ITraceServicePort traceService;
    // real mapper: the test checks what really reaches the service and what really goes out
    @Spy
    private ITraceDtoMapper traceDtoMapper = Mappers.getMapper(ITraceDtoMapper.class);
    @InjectMocks
    private TraceHandler traceHandler;

    @Captor
    private ArgumentCaptor<TraceModel> traceCaptor;

    private static final TraceRequestDto request = TraceRequestDtoTestBuilder.aTraceRequest().build();

    // ---------- saveStatusChange ----------

    @Test
    void saveStatusChangeShouldPassTheMappedTraceToTheService() {
        // the request has no history: the status goes as a separate argument
        TraceModel expected = TraceModelTestBuilder.aTrace().withHistory(null).build();

        traceHandler.saveStatusChange(request);

        verify(traceService).saveStatusChange(traceCaptor.capture(), eq(request.status()));
        assertThat(traceCaptor.getValue()).usingRecursiveComparison().isEqualTo(expected);
    }

    @ParameterizedTest
    @ValueSource(strings = {"PENDING", "IN_PREPARATION", "READY", "DELIVERED", "CANCELLED"})
    void saveStatusChangeShouldPassTheStatusOfTheRequestAsItArrives(String status) {
        TraceRequestDto requestWithStatus = TraceRequestDtoTestBuilder.aTraceRequest().withStatus(status).build();

        traceHandler.saveStatusChange(requestWithStatus);

        verify(traceService).saveStatusChange(any(TraceModel.class), eq(status));
    }

    @Test
    void saveStatusChangeShouldPropagateTheExceptionOfTheService() {
        TracePersistenceException persistenceError =
                new TracePersistenceException(SAVE_ERROR_MESSAGE, new RuntimeException("aws"));
        doThrow(persistenceError).when(traceService).saveStatusChange(any(), anyString());

        TracePersistenceException thrown = assertThrows(TracePersistenceException.class,
                () -> traceHandler.saveStatusChange(request));

        assertSame(persistenceError, thrown);
    }

    // ---------- getClientTraces ----------

    @Test
    void getClientTracesShouldReturnTheTracesOfTheServiceAsResponses() {
        when(traceService.getClientTraces(RESTAURANT_ID)).thenReturn(List.of(
                TraceModelTestBuilder.aTrace().withOrderId(2L).build(),
                TraceModelTestBuilder.aDeliveredTrace().build()));
        List<TraceResponseDto> expected = List.of(
                TraceResponseDtoTestBuilder.aTraceResponse().withOrderId(2L).build(),
                TraceResponseDtoTestBuilder.aDeliveredTraceResponse().build());

        List<TraceResponseDto> result = traceHandler.getClientTraces(RESTAURANT_ID);

        assertThat(result).usingRecursiveComparison().isEqualTo(expected);
    }

    @Test
    void getClientTracesShouldReturnAnEmptyListWhenTheClientHasNoTraces() {
        when(traceService.getClientTraces(RESTAURANT_ID)).thenReturn(List.of());

        assertTrue(traceHandler.getClientTraces(RESTAURANT_ID).isEmpty());
    }

    @Test
    void getClientTracesShouldPropagateTheExceptionOfTheService() {
        RuntimeException persistenceError = new RuntimeException();
        when(traceService.getClientTraces(anyLong())).thenThrow(persistenceError);

        RuntimeException thrown = assertThrows(RuntimeException.class,
                () -> traceHandler.getClientTraces(RESTAURANT_ID));

        assertSame(persistenceError, thrown);
    }
}
