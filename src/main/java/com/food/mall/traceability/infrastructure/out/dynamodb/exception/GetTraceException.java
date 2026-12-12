package com.food.mall.traceability.infrastructure.out.dynamodb.exception;

public class GetTraceException extends RuntimeException {

    public GetTraceException(String message, Throwable cause) {
        super(message, cause);
    }
}
