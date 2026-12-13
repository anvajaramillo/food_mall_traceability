package com.food.mall.traceability.domain.model;

import com.food.mall.traceability.domain.model.builder.OrderDurationModelBuilder;
import com.food.mall.traceability.domain.model.builder.OrderDurationModelTestBuilder;
import com.food.mall.traceability.domain.model.builder.StatusChangeModelTestBuilder;
import com.food.mall.traceability.domain.model.builder.TraceModelTestBuilder;
import com.food.mall.traceability.domain.usecase.TraceUseCase;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class OrderDurationModelBuilderTest {

    private static final String DELIVERED = "DELIVERED";

    @Test
    void aOrderDurationModelShouldMapTheTraceWithItsDuration() {
        OrderDurationModel expected = OrderDurationModelTestBuilder.anOrderDuration().build();

        OrderDurationModel result = OrderDurationModelBuilder.aOrderDurationModel(
                TraceModelTestBuilder.aReadyTrace().build());

        assertThat(result).usingRecursiveComparison().isEqualTo(expected);
    }

    @Test
    void aOrderDurationModelShouldUseTheLastStatusOfTheHistory() {
        // READY -> DELIVERED: the current status is DELIVERED
        TraceModel trace = TraceModelTestBuilder.aReadyTrace().withHistory(List.of(
                StatusChangeModelTestBuilder.aStatusChange().build(),
                StatusChangeModelTestBuilder.aStatusChange().withStatus(TraceUseCase.READY_STATUS).build(),
                StatusChangeModelTestBuilder.aStatusChange().withStatus(DELIVERED).build())).build();
        OrderDurationModel expected = OrderDurationModelTestBuilder.anOrderDuration().withStatus(DELIVERED).build();

        OrderDurationModel result = OrderDurationModelBuilder.aOrderDurationModel(trace);

        assertThat(result).usingRecursiveComparison().isEqualTo(expected);
    }

    @Test
    void aOrderDurationModelShouldLeaveTheStatusNullWhenThereIsNoHistory() {
        TraceModel trace = TraceModelTestBuilder.aReadyTrace().withHistory(null).build();

        assertNull(OrderDurationModelBuilder.aOrderDurationModel(trace).getStatus());
    }

    @Test
    void aOrderDurationModelShouldLeaveTheStatusNullWhenTheHistoryIsEmpty() {
        TraceModel trace = TraceModelTestBuilder.aReadyTrace().withHistory(List.of()).build();

        assertNull(OrderDurationModelBuilder.aOrderDurationModel(trace).getStatus());
    }

    @Test
    void durationOfShouldBeTheTimeBetweenInitAtAndEndAt() {
        TraceModel trace = TraceModelTestBuilder.aReadyTrace()
                .withEndAt(TraceModelTestBuilder.INIT_AT.plusMinutes(1).plusSeconds(2))
                .build();

        assertEquals(Duration.ofSeconds(62), OrderDurationModelBuilder.durationOf(trace));
    }

    @Test
    void durationOfShouldDropTheFractionOfSecond() {
        // 1 minute, 2 seconds and 999 ms -> 1 minute and 2 seconds
        TraceModel trace = TraceModelTestBuilder.aReadyTrace()
                .withEndAt(TraceModelTestBuilder.INIT_AT.plusSeconds(62).plusNanos(999_999_999))
                .build();

        assertEquals(Duration.ofSeconds(62), OrderDurationModelBuilder.durationOf(trace));
    }
}
