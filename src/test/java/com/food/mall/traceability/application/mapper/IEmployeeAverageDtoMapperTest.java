package com.food.mall.traceability.application.mapper;

import com.food.mall.traceability.application.dto.builder.response.EmployeeAverageResponseDtoTestBuilder;
import com.food.mall.traceability.application.dto.response.DurationResponseDto;
import com.food.mall.traceability.application.dto.response.EmployeeAverageResponseDto;
import com.food.mall.traceability.domain.model.builder.EmployeeAverageModelTestBuilder;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertNull;

class IEmployeeAverageDtoMapperTest {

    // Real MapStruct implementation: stateless, so it can be shared
    private static final IEmployeeAverageDtoMapper mapper = Mappers.getMapper(IEmployeeAverageDtoMapper.class);

    @Test
    void toResponseShouldMapTheAverageInMinutesAndSeconds() {
        EmployeeAverageResponseDto expected = EmployeeAverageResponseDtoTestBuilder.anEmployeeAverageResponse().build();

        EmployeeAverageResponseDto result = mapper.toResponse(EmployeeAverageModelTestBuilder.anEmployeeAverage().build());

        assertThat(result).usingRecursiveComparison().isEqualTo(expected);
    }

    @Test
    void toResponseShouldSplitTheAverageInMinutesAndSeconds() {
        EmployeeAverageResponseDto expected = EmployeeAverageResponseDtoTestBuilder.anEmployeeAverageResponse()
                .withFinishedOrders(2)
                .withAverageDuration(new DurationResponseDto(20, 31))
                .build();

        EmployeeAverageResponseDto result = mapper.toResponse(EmployeeAverageModelTestBuilder.anEmployeeAverage()
                .withFinishedOrders(2)
                .withAverageDuration(Duration.ofSeconds(1231))
                .build());

        assertThat(result).usingRecursiveComparison().isEqualTo(expected);
    }

    @Test
    void toResponseShouldLeaveTheAverageNullWhenTheEmployeeHasNone() {
        EmployeeAverageResponseDto expected =
                EmployeeAverageResponseDtoTestBuilder.anEmployeeWithoutAverageResponse().build();

        EmployeeAverageResponseDto result =
                mapper.toResponse(EmployeeAverageModelTestBuilder.anEmployeeWithoutAverage().build());

        assertThat(result).usingRecursiveComparison().isEqualTo(expected);
    }

    @Test
    void toResponseShouldReturnNullWhenTheModelIsNull() {
        assertNull(mapper.toResponse(null));
    }

    @Test
    void toResponseListShouldMapEveryEmployeeKeepingTheOrder() {
        List<EmployeeAverageResponseDto> expected = List.of(
                EmployeeAverageResponseDtoTestBuilder.anEmployeeAverageResponse().build(),
                EmployeeAverageResponseDtoTestBuilder.anEmployeeWithoutAverageResponse().withEmployeeId(8L).build());

        List<EmployeeAverageResponseDto> result = mapper.toResponseList(List.of(
                EmployeeAverageModelTestBuilder.anEmployeeAverage().build(),
                EmployeeAverageModelTestBuilder.anEmployeeWithoutAverage().withEmployeeId(8L).build()));

        assertThat(result).usingRecursiveComparison().isEqualTo(expected);
    }

    @Test
    void toResponseListShouldReturnAnEmptyListWhenThereAreNoEmployees() {
        assertThat(mapper.toResponseList(List.of())).isEmpty();
    }

    @Test
    void toResponseListShouldReturnNullWhenTheListIsNull() {
        assertNull(mapper.toResponseList(null));
    }
}
 