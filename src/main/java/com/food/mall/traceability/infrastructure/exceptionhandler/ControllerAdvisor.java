package com.food.mall.traceability.infrastructure.exceptionhandler;

import com.food.mall.traceability.infrastructure.out.dynamodb.exception.GetTraceException;
import com.food.mall.traceability.infrastructure.out.dynamodb.exception.TracePersistenceException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@RestControllerAdvice
public class ControllerAdvisor {

    private static final String VALIDATION_ERROR_MESSAGE = "La solicitud tiene datos inválidos";
    private static final String MALFORMED_REQUEST_MESSAGE = "El cuerpo de la solicitud no es válido o tiene un formato incorrecto";
    private static final String INTERNAL_ERROR_MESSAGE = "Ocurrió un error inesperado";
    private static final String INVALID_PARAMETER_MESSAGE = "El parámetro '%s' tiene un formato inválido";
    private static final String FORBIDDEN_MESSAGE = "No tienes permisos para realizar esta acción";

    // 400: Jakarta annotations on the DTO failed (@Valid)
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(error -> errors.putIfAbsent(error.getField(), error.getDefaultMessage()));
        return build(HttpStatus.BAD_REQUEST, VALIDATION_ERROR_MESSAGE, errors);
    }

    // 400: malformed JSON or wrong type (e.g. "orderId": "abc")
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleMalformedRequest(HttpMessageNotReadableException ex) {
        return build(HttpStatus.BAD_REQUEST, MALFORMED_REQUEST_MESSAGE, Map.of());
    }

    // 400: constraints on path variables or request params failed (e.g. @Positive restaurantId)
    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ErrorResponse> handleMethodValidation(HandlerMethodValidationException ex) {
        Map<String, String> errors = new LinkedHashMap<>();
        ex.getParameterValidationResults().forEach(result -> result.getResolvableErrors()
                .forEach(error -> errors.putIfAbsent(result.getMethodParameter().getParameterName(),
                        error.getDefaultMessage())));
        return build(HttpStatus.BAD_REQUEST, VALIDATION_ERROR_MESSAGE, errors);
    }

    // 400: path variable or request param with the wrong type (e.g. /restaurants/abc)
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        return build(HttpStatus.BAD_REQUEST, String.format(INVALID_PARAMETER_MESSAGE, ex.getName()), Map.of());
    }

    // 403: @PreAuthorize rejected the role (raised inside the controller, so it does not reach SecurityErrorHandler)
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDenied(AccessDeniedException ex) {
        return build(HttpStatus.FORBIDDEN, FORBIDDEN_MESSAGE, Map.of());
    }

    // 503: DynamoDB could not be reached or rejected the request (e.g. expired SSO session)
    @ExceptionHandler({TracePersistenceException.class, GetTraceException.class})
    public ResponseEntity<ErrorResponse> handleTracePersistence(RuntimeException ex) {
        log.error("Error en DynamoDB", ex);
        return build(HttpStatus.SERVICE_UNAVAILABLE, ex.getMessage(), Map.of());
    }

    // 500: anything else, without exposing internal details to the client
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGeneric(Exception ex) {
        log.error("Error no controlado", ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, INTERNAL_ERROR_MESSAGE, Map.of());
    }

    private ResponseEntity<ErrorResponse> build(HttpStatus status, String message, Map<String, String> errors) {
        return ResponseEntity.status(status)
                .body(ErrorResponse.of(status.value(), message, errors));
    }
}
