package com.food.mall.traceability.application.mapper;

import com.food.mall.traceability.application.dto.request.TraceRequestDto;
import com.food.mall.traceability.application.dto.response.DurationResponseDto;
import com.food.mall.traceability.application.dto.response.EmployeeAverageResponseDto;
import com.food.mall.traceability.application.dto.response.OrderDurationResponseDto;
import com.food.mall.traceability.application.dto.response.TraceResponseDto;
import com.food.mall.traceability.domain.model.EmployeeAverageModel;
import com.food.mall.traceability.domain.model.OrderDurationModel;
import com.food.mall.traceability.domain.model.TraceModel;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

import java.time.Duration;
import java.util.List;

@Mapper(componentModel = "spring",
        unmappedTargetPolicy = ReportingPolicy.IGNORE,
        unmappedSourcePolicy = ReportingPolicy.IGNORE)
public interface ITraceDtoMapper {

    // status is not part of the trace: it goes to the use case as a separate argument
    TraceModel toModel(TraceRequestDto trace);

    // restaurantId, clientId, ownerId and employeeId are not returned to the client
    TraceResponseDto toResponse(TraceModel trace);

    List<TraceResponseDto> toResponseList(List<TraceModel> traces);
}
