package com.food.mall.traceability.application.mapper;

import com.food.mall.traceability.application.dto.builder.request.TraceRequestDtoTestBuilder;
import com.food.mall.traceability.domain.model.TraceModel;
import com.food.mall.traceability.domain.model.builder.TraceModelTestBuilder;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertNull;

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
        TraceModel expected = TraceModelTestBuilder.aDeliveredTrace().withHistory(null).build();

        TraceModel result = mapper.toModel(TraceRequestDtoTestBuilder.aDeliveredRequest().build());

        assertThat(result).usingRecursiveComparison().isEqualTo(expected);
    }

    @Test
    void toModelShouldReturnNullWhenTheRequestIsNull() {
        assertNull(mapper.toModel(null));
    }
}