package com.food.mall.traceability.infrastructure.exceptionhandler;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Map;

public record ErrorResponse(
        int status,
        String message,
        Map<String, String> errors,
        LocalDateTime timestamp
) {

    private static final ZoneId ZONE_ID = ZoneId.of("America/Bogota");

    public static ErrorResponse of(int status, String message) {
        return new ErrorResponse(status, message, Map.of(), LocalDateTime.now(ZONE_ID));
    }

    public static ErrorResponse of(int status, String message, Map<String, String> errors) {
        return new ErrorResponse(status, message, errors, LocalDateTime.now(ZONE_ID));
    }
}