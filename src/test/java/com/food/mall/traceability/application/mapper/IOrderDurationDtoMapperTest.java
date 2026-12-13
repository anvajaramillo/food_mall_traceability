package com.food.mall.traceability.application.mapper;

import com.food.mall.traceability.application.dto.builder.response.OrderDurationResponseDtoTestBuilder;
import com.food.mall.traceability.application.dto.response.DurationResponseDto;
import com.food.mall.traceability.application.dto.response.OrderDurationResponseDto;
import com.food.mall.traceability.domain.model.builder.OrderDurationModelTestBuilder;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IOrderDurationDtoMapperTest {

    // Real MapStruct implementation: stateless, so it can be shared
    private static final IOrderDurationDtoMapper mapper = Mappers.getMapper(IOrderDurationDtoMapper.class);

    @Test
    void toResponseShouldMapTheOrderWithItsDurationInMinutesAndSeconds() {
        OrderDurationResponseDto expected = OrderDurationResponseDtoTestBuilder.anOrderDurationResponse().build();

        OrderDurationResponseDto result = mapper.toResponse(OrderDurationModelTestBuilder.anOrderDuration().build());

        assertThat(result).usingRecursiveComparison().isEqualTo(expected);
    }

    @Test
    void toResponseShouldSplitTheDurationInMinutesAndSeconds() {
        OrderDurationResponseDto expected = OrderDurationResponseDtoTestBuilder.anOrderDurationResponse()
                .withDuration(new DurationResponseDto(1, 2))
                .build();

        OrderDurationResponseDto result = mapper.toResponse(OrderDurationModelTestBuilder.anOrderDuration()
                .withDuration(Duration.ofSeconds(62))
                .build());

        assertThat(result).usingRecursiveComparison().isEqualTo(expected);
    }

    @Test
    void toResponseShouldLeaveTheDurationNullWhenTheOrderHasNone() {
        OrderDurationResponseDto expected = OrderDurationResponseDtoTestBuilder.anOrderDurationResponse()
                .withEndAt(null)
                .withDuration(null)
                .build();

        OrderDurationResponseDto result = mapper.toResponse(OrderDurationModelTestBuilder.anOrderDuration()
                .withEndAt(null)
                .withDuration(null)
                .build());

        assertThat(result).usingRecursiveComparison().isEqualTo(expected);
    }

    @Test
    void toResponseShouldReturnNullWhenTheModelIsNull() {
        assertNull(mapper.toResponse(null));
    }

    @Test
    void toResponseListShouldMapEveryOrderKeepingTheOrder() {
        List<OrderDurationResponseDto> expected = List.of(
                OrderDurationResponseDtoTestBuilder.anOrderDurationResponse().withOrderId(2L).build(),
                OrderDurationResponseDtoTestBuilder.anOrderDurationResponse().build());

        List<OrderDurationResponseDto> result = mapper.toResponseList(List.of(
                OrderDurationModelTestBuilder.anOrderDuration().withOrderId(2L).build(),
                OrderDurationModelTestBuilder.anOrderDuration().build()));

        assertThat(result).usingRecursiveComparison().isEqualTo(expected);
    }

    @Test
    void toResponseListShouldReturnAnEmptyListWhenThereAreNoOrders() {
        assertTrue(mapper.toResponseList(List.of()).isEmpty());
    }

    @Test
    void toResponseListShouldReturnNullWhenTheListIsNull() {
        assertNull(mapper.toResponseList(null));
    }
}
