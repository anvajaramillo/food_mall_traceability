package com.food.mall.traceability.infrastructure.out.dynamodb.entity.builder;

import com.food.mall.traceability.infrastructure.out.dynamodb.entity.StatusChangeEntity;

// same values as StatusChangeModelTestBuilder, with the date in the text format stored in DynamoDB
public class StatusChangeEntityTestBuilder {

    public static final String STATUS = "PENDING";
    public static final String DATE_TIME = "2026-12-11T15:00:15.123456000-05:00[America/Bogota]";

    private String status = STATUS;
    private String dateTime = DATE_TIME;

    private StatusChangeEntityTestBuilder() {
    }

    // First status of an order
    public static StatusChangeEntityTestBuilder aStatusChangeEntity() {
        return new StatusChangeEntityTestBuilder();
    }

    public StatusChangeEntityTestBuilder withStatus(String status) {
        this.status = status;
        return this;
    }

    public StatusChangeEntityTestBuilder withDateTime(String dateTime) {
        this.dateTime = dateTime;
        return this;
    }

    public StatusChangeEntity build() {
        return new StatusChangeEntity(status, dateTime);
    }
}
