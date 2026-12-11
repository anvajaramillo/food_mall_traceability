package com.food.mall.traceability.domain.model.builder;

import com.food.mall.traceability.domain.model.StatusChangeModel;

import java.time.ZoneId;
import java.time.ZonedDateTime;

public class StatusChangeModelTestBuilder {

    public static final String STATUS = "PENDING";
    public static final ZonedDateTime DATE_TIME =
            ZonedDateTime.of(2026, 12, 11, 15, 0, 15, 123456000, ZoneId.of("America/Bogota"));

    private String status = STATUS;
    private ZonedDateTime dateTime = DATE_TIME;

    private StatusChangeModelTestBuilder() {
    }

    // First status of an order
    public static StatusChangeModelTestBuilder aStatusChange() {
        return new StatusChangeModelTestBuilder();
    }

    public StatusChangeModelTestBuilder withStatus(String status) {
        this.status = status;
        return this;
    }

    public StatusChangeModelTestBuilder withDateTime(ZonedDateTime dateTime) {
        this.dateTime = dateTime;
        return this;
    }

    public StatusChangeModel build() {
        return new StatusChangeModel(status, dateTime);
    }
}