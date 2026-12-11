package com.food.mall.traceability.infrastructure.out.dynamodb.adapter;

import com.food.mall.traceability.domain.model.StatusChangeModel;
import com.food.mall.traceability.domain.model.TraceModel;
import com.food.mall.traceability.domain.spi.persistence.ITracePersistencePort;
import com.food.mall.traceability.infrastructure.configuration.properties.AwsProperties;
import com.food.mall.traceability.infrastructure.out.dynamodb.exception.TracePersistenceException;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
@AllArgsConstructor
public class TraceDynamoDbAdapter implements ITracePersistencePort {

    // e.g. 2026-12-11T15:00:00.123456789-05:00[America/Bogota]: always the same length, so the text order of the
    // sort keys is the date order (toString() drops zero seconds and trailing zero nanos, which would break it)
    public static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSSSSSSSSXXX'['VV']'");

    private static final ZoneId ZONE_ID = ZoneId.of("America/Bogota");

    private static final String ORDER_ID = "orderId";
    private static final String RESTAURANT_ID = "restaurantId";
    private static final String CLIENT_ID = "clientId";
    private static final String OWNER_ID = "ownerId";
    private static final String EMPLOYEE_ID = "employeeId";
    private static final String INIT_AT = "initAt";
    private static final String END_AT = "endAt";
    private static final String HISTORY = "history";
    private static final String STATUS = "status";
    private static final String DATE_TIME = "dateTime";

    private static final String PERSISTENCE_ERROR_MESSAGE = "No se pudo guardar la trazabilidad del pedido";

    private final DynamoDbClient dynamoDbClient;
    private final AwsProperties awsProperties;

    @Override
    public void saveTrace(TraceModel trace, StatusChangeModel statusChange) {
        StringBuilder updateExpression = new StringBuilder("SET ");
        Map<String, String> names = new HashMap<>();
        Map<String, AttributeValue> values = new HashMap<>();

        buildSaveQuery(updateExpression, names, values, trace, statusChange);

        UpdateItemRequest request = UpdateItemRequest.builder()
                .tableName(awsProperties.dynamodb().tracesTable())
                .key(Map.of(ORDER_ID, number(trace.getOrderId())))
                .updateExpression(updateExpression.toString())
                .expressionAttributeNames(names)
                .expressionAttributeValues(values)
                .build();
        try {
            dynamoDbClient.updateItem(request);
        } catch (SdkException ex) {
            // covers AWS errors and client errors (e.g. expired SSO session, no network)
            throw new TracePersistenceException(PERSISTENCE_ERROR_MESSAGE, ex);
        }
    }

    private void buildSaveQuery(StringBuilder updateExpression,
                                Map<String, String> names,
                                Map<String, AttributeValue> values,
                                TraceModel trace,
                                StatusChangeModel statusChange) {
        // UpdateItem creates the item when the orderId does not exist and updates it when it does,
        // in a single atomic call (no separate read before writing)
        updateExpression
                .append("#restaurantId = :restaurantId, ")
                .append("#clientId = :clientId, ")
                .append("#ownerId = :ownerId, ")
                // if_not_exists keeps the original value when the trace already exists (first call wins)
                .append("#initAt = if_not_exists(#initAt, :initAt), ")
                .append("#history = list_append(if_not_exists(#history, :emptyHistory), :statusChange)");

        // DynamoDB rejects names or values that the expression does not use, so optional ones are added only when present
        names.put("#restaurantId", RESTAURANT_ID);
        names.put("#clientId", CLIENT_ID);
        names.put("#ownerId", OWNER_ID);
        names.put("#initAt", INIT_AT);
        names.put("#history", HISTORY);

        values.put(":restaurantId", number(trace.getRestaurantId()));
        values.put(":clientId", number(trace.getClientId()));
        values.put(":ownerId", number(trace.getOwnerId()));
        values.put(":initAt", date(trace.getInitAt()));
        values.put(":emptyHistory", AttributeValue.fromL(List.of()));
        values.put(":statusChange", AttributeValue.fromL(List.of(toAttribute(statusChange))));

        // employeeId is a key of employee-index: it cannot be stored as null, so it is only written when it arrives
        if (trace.getEmployeeId() != null) {
            updateExpression.append(", #employeeId = :employeeId");
            names.put("#employeeId", EMPLOYEE_ID);
            values.put(":employeeId", number(trace.getEmployeeId()));
        }
        if (trace.getEndAt() != null) {
            updateExpression.append(", #endAt = :endAt");
            names.put("#endAt", END_AT);
            values.put(":endAt", date(trace.getEndAt()));
        }
    }

    // each history entry is a map {status, dateTime}
    private AttributeValue toAttribute(StatusChangeModel statusChange) {
        return AttributeValue.fromM(Map.of(
                STATUS, AttributeValue.fromS(statusChange.status()),
                DATE_TIME, date(statusChange.dateTime())));
    }

    // DynamoDB sends numbers as text inside the "N" type
    private AttributeValue number(Long value) {
        return AttributeValue.fromN(String.valueOf(value));
    }

    // the date is moved to America/Bogota first: a date sent only with offset (-05:00) or in another zone
    // is stored with the same text standard as the rest
    private AttributeValue date(ZonedDateTime value) {
        return AttributeValue.fromS(value.withZoneSameInstant(ZONE_ID).format(DATE_FORMATTER));
    }
}