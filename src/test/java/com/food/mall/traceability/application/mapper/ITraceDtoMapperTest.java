package com.food.mall.traceability.application.mapper;

import com.food.mall.traceability.application.dto.builder.request.TraceRequestDtoTestBuilder;
import com.food.mall.traceability.application.dto.builder.response.TraceResponseDtoTestBuilder;
import com.food.mall.traceability.application.dto.response.TraceResponseDto;
import com.food.mall.traceability.domain.model.TraceModel;
import com.food.mall.traceability.domain.model.builder.TraceModelTestBuilder;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ITraceDtoMapperTest {

    // Real MapStruct implementation: stateless, so it can be shared
    private static final ITraceDtoMapper mapper = Mappers.getMapper(ITraceDtoMapper.class);

    @Test
    void toModelShouldMapTheIdsAndDatesOfTheFirstStatus() {
        // the request has no history: the status goes to the use case as a separate argument
        TraceModel expected = TraceModelTestBuilder.aTrace().withHistory(null).build();

        TraceModel result = mapper.toModel(TraceRequestDtoTestBuilder.aTraceRequest().build());

        assertThat(result).usingRecursiveComparison().isEqualTo(expected);
    }

    @Test
    void toModelShouldMapTheEmployeeAndEndAtWhenTheOrderIsDelivered() {
        TraceModel expected = TraceModelTestBuilder.aStoredDeliveredTrace().withHistory(null).build();

        TraceModel result = mapper.toModel(TraceRequestDtoTestBuilder.aDeliveredRequest().build());

        assertThat(result).usingRecursiveComparison().isEqualTo(expected);
    }

    @Test
    void toModelShouldReturnNullWhenTheRequestIsNull() {
        assertNull(mapper.toModel(null));
    }

    @Test
    void toResponseShouldMapTheOrderDatesAndHistory() {
        TraceResponseDto expected = TraceResponseDtoTestBuilder.aTraceResponse().build();

        TraceResponseDto result = mapper.toResponse(TraceModelTestBuilder.aTrace().build());

        assertThat(result).usingRecursiveComparison().isEqualTo(expected);
    }

    @Test
    void toResponseShouldMapTheEndAtWhenTheOrderIsDelivered() {
        TraceResponseDto expected = TraceResponseDtoTestBuilder.aDeliveredTraceResponse().build();

        // restaurantId, clientId, ownerId and employeeId are not part of the response
        TraceResponseDto result = mapper.toResponse(TraceModelTestBuilder.aStoredDeliveredTrace().build());

        assertThat(result).usingRecursiveComparison().isEqualTo(expected);
    }

    @Test
    void toResponseShouldReturnNullWhenTheTraceIsNull() {
        assertNull(mapper.toResponse(null));
    }

    @Test
    void toResponseListShouldKeepTheOrderOfTheTraces() {
        List<TraceModel> traces = List.of(
                TraceModelTestBuilder.aTrace().withOrderId(2L).build(),
                TraceModelTestBuilder.aTrace().withOrderId(1L).build());
        List<TraceResponseDto> expected = List.of(
                TraceResponseDtoTestBuilder.aTraceResponse().withOrderId(2L).build(),
                TraceResponseDtoTestBuilder.aTraceResponse().withOrderId(1L).build());

        List<TraceResponseDto> result = mapper.toResponseList(traces);

        assertThat(result).usingRecursiveComparison().isEqualTo(expected);
    }

    @Test
    void toResponseListShouldReturnAnEmptyListWhenThereAreNoTraces() {
        assertTrue(mapper.toResponseList(List.of()).isEmpty());
    }
}
