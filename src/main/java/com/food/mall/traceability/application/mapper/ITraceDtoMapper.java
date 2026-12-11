package com.food.mall.traceability.application.mapper;

import com.food.mall.traceability.application.dto.request.TraceRequestDto;
import com.food.mall.traceability.domain.model.TraceModel;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring",
        unmappedTargetPolicy = ReportingPolicy.IGNORE,
        unmappedSourcePolicy = ReportingPolicy.IGNORE)
public interface ITraceDtoMapper {

    // status is not part of the trace: it goes to the use case as a separate argument
    TraceModel toModel(TraceRequestDto trace);
}