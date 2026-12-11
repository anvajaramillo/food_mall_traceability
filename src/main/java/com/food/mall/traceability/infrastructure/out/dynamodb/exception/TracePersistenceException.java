package com.food.mall.traceability.infrastructure.out.dynamodb.exception;

public class TracePersistenceException extends RuntimeException {

    public TracePersistenceException(String message, Throwable cause) {
        super(message, cause);
    }
}