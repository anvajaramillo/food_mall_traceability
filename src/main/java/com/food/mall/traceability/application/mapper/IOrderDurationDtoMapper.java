package com.food.mall.traceability.application.mapper;

import com.food.mall.traceability.application.dto.response.OrderDurationResponseDto;
import com.food.mall.traceability.domain.model.OrderDurationModel;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

import java.util.List;

@Mapper(componentModel = "spring",
        unmappedTargetPolicy = ReportingPolicy.IGNORE,
        unmappedSourcePolicy = ReportingPolicy.IGNORE)
public interface IOrderDurationDtoMapper extends IDurationDtoMapper {

    OrderDurationResponseDto toResponse(OrderDurationModel orderDuration);

    List<OrderDurationResponseDto> toResponseList(List<OrderDurationModel> orderDurations);
}
