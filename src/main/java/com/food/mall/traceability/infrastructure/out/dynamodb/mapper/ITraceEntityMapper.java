package com.food.mall.traceability.infrastructure.out.dynamodb.mapper;

import com.food.mall.traceability.domain.model.StatusChangeModel;
import com.food.mall.traceability.domain.model.TraceModel;
import com.food.mall.traceability.infrastructure.out.dynamodb.entity.StatusChangeEntity;
import com.food.mall.traceability.infrastructure.out.dynamodb.entity.TraceEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Mapper(componentModel = "spring",
        unmappedTargetPolicy = ReportingPolicy.IGNORE,
        unmappedSourcePolicy = ReportingPolicy.IGNORE)
public interface ITraceEntityMapper {

    // e.g. 2026-12-11T15:00:00.123456789-05:00[America/Bogota]: always the same length, so the text order of the
    // sort keys is the date order (toString() drops zero seconds and trailing zero nanos, which would break it)
    DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSSSSSSSSXXX'['VV']'");
    ZoneId ZONE_ID = ZoneId.of("America/Bogota");

    // the history is set by the adapter with only the new status change
    @Mapping(target = "history", ignore = true)
    TraceEntity toEntity(TraceModel trace);

    StatusChangeEntity toEntity(StatusChangeModel statusChange);

    // reading: the full history comes from DynamoDB
    TraceModel toModel(TraceEntity entity);

    StatusChangeModel toModel(StatusChangeEntity entity);

    List<TraceModel> toModelList(List<TraceEntity> entities);

    // MapStruct uses this method for every ZonedDateTime -> String field (initAt, endAt, dateTime)
    // the date is moved to America/Bogota first: a date sent only with offset (-05:00) or in another zone
    // is stored with the same text standard as the rest
    default String toText(ZonedDateTime date) {
        return date == null ? null : date.withZoneSameInstant(ZONE_ID).format(DATE_FORMATTER);
    }

    // MapStruct uses this method for every String -> ZonedDateTime field when reading
    default ZonedDateTime toDate(String text) {
        return text == null ? null : ZonedDateTime.parse(text, DATE_FORMATTER);
    }
}
