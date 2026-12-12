package com.food.mall.traceability.infrastructure.out.dynamodb.mapper;

import com.food.mall.traceability.domain.model.StatusChangeModel;
import com.food.mall.traceability.domain.model.TraceModel;
import com.food.mall.traceability.domain.model.builder.StatusChangeModelTestBuilder;
import com.food.mall.traceability.domain.model.builder.TraceModelTestBuilder;
import com.food.mall.traceability.infrastructure.out.dynamodb.entity.StatusChangeEntity;
import com.food.mall.traceability.infrastructure.out.dynamodb.entity.TraceEntity;
import com.food.mall.traceability.infrastructure.out.dynamodb.entity.builder.StatusChangeEntityTestBuilder;
import com.food.mall.traceability.infrastructure.out.dynamodb.entity.builder.TraceEntityTestBuilder;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ITraceEntityMapperTest {

    private final ITraceEntityMapper traceEntityMapper = Mappers.getMapper(ITraceEntityMapper.class);

    @Test
    void toEntityShouldMapTheTraceWithoutEmployeeAndEndAt() {
        // the history of the model is ignored: the adapter sets only the new change
        TraceEntity expected = TraceEntityTestBuilder.aTraceEntity().withHistory(null).build();

        TraceEntity result = traceEntityMapper.toEntity(TraceModelTestBuilder.aTrace().build());

        assertThat(result).usingRecursiveComparison().isEqualTo(expected);
    }

    @Test
    void toEntityShouldMapEmployeeAndEndAtWhenTheyArrive() {
        TraceEntity expected = TraceEntityTestBuilder.aDeliveredTraceEntity().withHistory(null).build();

        TraceEntity result = traceEntityMapper.toEntity(TraceModelTestBuilder.aDeliveredTrace().build());

        assertThat(result).usingRecursiveComparison().isEqualTo(expected);
    }

    @Test
    void toEntityShouldReturnNullWhenTheTraceIsNull() {
        assertNull(traceEntityMapper.toEntity((TraceModel) null));
    }

    @Test
    void toEntityShouldMapTheStatusChangeWithTheFixedFormat() {
        StatusChangeEntity expected = StatusChangeEntityTestBuilder.aStatusChangeEntity().build();

        StatusChangeEntity result = traceEntityMapper.toEntity(StatusChangeModelTestBuilder.aStatusChange().build());

        assertThat(result).usingRecursiveComparison().isEqualTo(expected);
    }

    @Test
    void toEntityShouldReturnNullWhenTheStatusChangeIsNull() {
        assertNull(traceEntityMapper.toEntity((StatusChangeModel) null));
    }

    @Test
    void toTextShouldMoveTheDateToBogotaWhenItArrivesInUtc() {
        // same instant as INIT_AT (15:00 in Bogota), sent in UTC
        ZonedDateTime utcDate = TraceModelTestBuilder.INIT_AT.withZoneSameInstant(ZoneOffset.UTC);

        assertEquals(TraceEntityTestBuilder.INIT_AT, traceEntityMapper.toText(utcDate));
    }

    @Test
    void toTextShouldMoveTheDateToBogotaWhenItArrivesOnlyWithOffset() {
        ZonedDateTime offsetDate = TraceModelTestBuilder.INIT_AT.withZoneSameInstant(ZoneOffset.ofHours(-5));

        assertEquals(TraceEntityTestBuilder.INIT_AT, traceEntityMapper.toText(offsetDate));
    }

    @Test
    void toTextShouldKeepZeroSecondsAndNanosSoTheLengthIsAlwaysTheSame() {
        ZonedDateTime withNanos = ZonedDateTime.of(2026, 12, 11, 15, 0, 0, 123456789, ZoneId.of("America/Bogota"));

        // toString() would print 15:00-05:00 and 15:00:00.123456789-05:00 (different lengths)
        assertEquals("2026-12-11T15:00:00.123456789-05:00[America/Bogota]", traceEntityMapper.toText(withNanos));
        assertEquals(TraceEntityTestBuilder.INIT_AT.length(), traceEntityMapper.toText(withNanos).length());
    }

    @Test
    void toTextShouldReturnNullWhenTheDateIsNull() {
        assertNull(traceEntityMapper.toText(null));
    }
}
