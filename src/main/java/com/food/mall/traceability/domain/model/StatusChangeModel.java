package com.food.mall.traceability.domain.model;

import java.time.ZonedDateTime;

public record StatusChangeModel(String status, ZonedDateTime dateTime) {
}
