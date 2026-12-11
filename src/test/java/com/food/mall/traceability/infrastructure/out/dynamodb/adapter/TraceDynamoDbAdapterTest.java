package com.food.mall.traceability.infrastructure.out.dynamodb.adapter;

import com.food.mall.traceability.domain.model.StatusChangeModel;
import com.food.mall.traceability.domain.model.TraceModel;
import com.food.mall.traceability.domain.model.builder.StatusChangeModelTestBuilder;
import com.food.mall.traceability.domain.model.builder.TraceModelTestBuilder;
import com.food.mall.traceability.infrastructure.configuration.properties.AwsProperties;
import com.food.mall.traceability.infrastructure.out.dynamodb.exception.TracePersistenceException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.DynamoDbException;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemResponse;

import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TraceDynamoDbAdapterTest {

    private static final String TABLE_NAME = "food_mall_traces";
    private static final String PERSISTENCE_ERROR_MESSAGE = "No se pudo guardar la trazabilidad del pedido";
    // fixed text standard of the dates stored in DynamoDB
    private static final String INIT_AT_TEXT = "2026-12-11T15:00:00.000000000-05:00[America/Bogota]";
    private static final String END_AT_TEXT = "2026-12-11T15:40:00.000000000-05:00[America/Bogota]";
    private static final String STATUS_CHANGE_DATE_TEXT = "2026-12-11T15:00:15.123456000-05:00[America/Bogota]";
    private static final String BASE_UPDATE_EXPRESSION = "SET #restaurantId = :restaurantId, "
            + "#clientId = :clientId, "
            + "#ownerId = :ownerId, "
            + "#initAt = if_not_exists(#initAt, :initAt), "
            + "#history = list_append(if_not_exists(#history, :emptyHistory), :statusChange)";
    private static final String EMPLOYEE_ID_EXPRESSION = ", #employeeId = :employeeId";
    private static final String END_AT_EXPRESSION = ", #endAt = :endAt";
    private static final Long EMPLOYEE_ID = 7L;

    @Mock
    private DynamoDbClient dynamoDbClient;
    @Spy
    private AwsProperties awsProperties = new AwsProperties("us-east-2", "food-mall",
            new AwsProperties.Dynamodb(TABLE_NAME));
    @InjectMocks
    private TraceDynamoDbAdapter traceDynamoDbAdapter;

    @Captor
    private ArgumentCaptor<UpdateItemRequest> requestCaptor;

    private static final StatusChangeModel pendingChange = StatusChangeModelTestBuilder.aStatusChange().build();

    // Saves the trace and returns the request sent to DynamoDB
    private UpdateItemRequest saveAndCapture(TraceModel trace, StatusChangeModel statusChange) {
        when(dynamoDbClient.updateItem(any(UpdateItemRequest.class))).thenReturn(UpdateItemResponse.builder().build());
        traceDynamoDbAdapter.saveTrace(trace, statusChange);
        verify(dynamoDbClient).updateItem(requestCaptor.capture());
        return requestCaptor.getValue();
    }

    @Test
    void saveTraceShouldUseTheTableFromPropertiesAndTheOrderIdAsKey() {
        UpdateItemRequest request = saveAndCapture(TraceModelTestBuilder.aTrace().build(), pendingChange);

        assertEquals(TABLE_NAME, request.tableName());
        assertEquals(Map.of("orderId", AttributeValue.fromN("1")), request.key());
    }

    @Test
    void saveTraceShouldNotUseConditionSoItCreatesOrUpdatesTheItem() {
        UpdateItemRequest request = saveAndCapture(TraceModelTestBuilder.aTrace().build(), pendingChange);

        // without condition UpdateItem creates the item when it does not exist
        assertNull(request.conditionExpression());
    }

    @Test
    void saveTraceShouldOnlySetTheFixedAttributesWhenEmployeeAndEndAtAreNull() {
        UpdateItemRequest request = saveAndCapture(TraceModelTestBuilder.aTrace().build(), pendingChange);

        assertEquals(BASE_UPDATE_EXPRESSION, request.updateExpression());
        assertEquals(Map.of(
                "#restaurantId", "restaurantId",
                "#clientId", "clientId",
                "#ownerId", "ownerId",
                "#initAt", "initAt",
                "#history", "history"), request.expressionAttributeNames());
    }

    @Test
    void saveTraceShouldSendTheIdsAsNumbersAndInitAtWithTheFixedFormat() {
        UpdateItemRequest request = saveAndCapture(TraceModelTestBuilder.aTrace().build(), pendingChange);

        Map<String, AttributeValue> values = request.expressionAttributeValues();
        assertEquals(AttributeValue.fromN("3"), values.get(":restaurantId"));
        assertEquals(AttributeValue.fromN("12"), values.get(":clientId"));
        assertEquals(AttributeValue.fromN("2"), values.get(":ownerId"));
        assertEquals(AttributeValue.fromS(INIT_AT_TEXT), values.get(":initAt"));
        assertEquals(AttributeValue.fromL(List.of()), values.get(":emptyHistory"));
        assertFalse(values.containsKey(":employeeId"));
        assertFalse(values.containsKey(":endAt"));
    }

    @Test
    void saveTraceShouldAppendTheStatusChangeAsAListWithOneMap() {
        UpdateItemRequest request = saveAndCapture(TraceModelTestBuilder.aTrace().build(), pendingChange);

        AttributeValue expectedChange = AttributeValue.fromL(List.of(AttributeValue.fromM(Map.of(
                "status", AttributeValue.fromS(StatusChangeModelTestBuilder.STATUS),
                "dateTime", AttributeValue.fromS(STATUS_CHANGE_DATE_TEXT)))));
        assertEquals(expectedChange, request.expressionAttributeValues().get(":statusChange"));
    }

    @Test
    void saveTraceShouldSetTheEmployeeWhenItArrives() {
        StatusChangeModel inPreparation = StatusChangeModelTestBuilder.aStatusChange().withStatus("IN_PREPARATION").build();

        UpdateItemRequest request = saveAndCapture(TraceModelTestBuilder.anInPreparationTrace().build(), inPreparation);

        assertEquals(BASE_UPDATE_EXPRESSION + EMPLOYEE_ID_EXPRESSION, request.updateExpression());
        assertEquals("employeeId", request.expressionAttributeNames().get("#employeeId"));
        assertEquals(AttributeValue.fromN(String.valueOf(EMPLOYEE_ID)),
                request.expressionAttributeValues().get(":employeeId"));
        assertFalse(request.expressionAttributeNames().containsKey("#endAt"));
    }

    @Test
    void saveTraceShouldSetTheEmployeeAndEndAtWhenTheOrderIsDelivered() {
        StatusChangeModel delivered = StatusChangeModelTestBuilder.aStatusChange().withStatus("DELIVERED").build();

        UpdateItemRequest request = saveAndCapture(TraceModelTestBuilder.aDeliveredTrace().build(), delivered);

        assertEquals(BASE_UPDATE_EXPRESSION + EMPLOYEE_ID_EXPRESSION + END_AT_EXPRESSION, request.updateExpression());
        assertEquals("endAt", request.expressionAttributeNames().get("#endAt"));
        assertEquals(AttributeValue.fromS(END_AT_TEXT), request.expressionAttributeValues().get(":endAt"));
    }

    @Test
    void saveTraceShouldSetEndAtWithoutEmployeeWhenAPendingOrderIsCancelled() {
        StatusChangeModel cancelled = StatusChangeModelTestBuilder.aStatusChange().withStatus("CANCELLED").build();
        TraceModel trace = TraceModelTestBuilder.aTrace().withEndAt(TraceModelTestBuilder.END_AT).build();

        UpdateItemRequest request = saveAndCapture(trace, cancelled);

        assertEquals(BASE_UPDATE_EXPRESSION + END_AT_EXPRESSION, request.updateExpression());
        assertFalse(request.expressionAttributeValues().containsKey(":employeeId"));
    }

    @Test
    void saveTraceShouldStoreDatesInBogotaZoneEvenIfTheyArriveWithOnlyAnOffsetOrInUtc() {
        // same instants as INIT_AT and the status change date, written in UTC and with offset only
        TraceModel trace = TraceModelTestBuilder.aTrace()
                .withInitAt(ZonedDateTime.of(2026, 12, 11, 20, 0, 0, 0, ZoneOffset.UTC))
                .build();
        StatusChangeModel change = StatusChangeModelTestBuilder.aStatusChange()
                .withDateTime(ZonedDateTime.of(2026, 12, 11, 15, 0, 15, 123456000, ZoneOffset.ofHours(-5)))
                .build();

        UpdateItemRequest request = saveAndCapture(trace, change);

        assertEquals(AttributeValue.fromS(INIT_AT_TEXT), request.expressionAttributeValues().get(":initAt"));
        String storedChangeDate = request.expressionAttributeValues().get(":statusChange").l().getFirst()
                .m().get("dateTime").s();
        assertEquals(STATUS_CHANGE_DATE_TEXT, storedChangeDate);
    }

    @Test
    void saveTraceShouldThrowTracePersistenceExceptionWhenAwsCannotBeReached() {
        // e.g. expired SSO session or no network
        SdkException clientError = SdkClientException.create("Unable to load credentials");
        when(dynamoDbClient.updateItem(any(UpdateItemRequest.class))).thenThrow(clientError);
        TraceModel trace = TraceModelTestBuilder.aTrace().build();

        TracePersistenceException thrown = assertThrows(TracePersistenceException.class,
                () -> traceDynamoDbAdapter.saveTrace(trace, pendingChange));

        assertEquals(PERSISTENCE_ERROR_MESSAGE, thrown.getMessage());
        assertSame(clientError, thrown.getCause());
    }

    @Test
    void saveTraceShouldThrowTracePersistenceExceptionWhenDynamoDbRejectsTheRequest() {
        // e.g. the table does not exist or a value has the wrong type for an index key
        SdkException serviceError = DynamoDbException.builder().message("Requested resource not found").build();
        when(dynamoDbClient.updateItem(any(UpdateItemRequest.class))).thenThrow(serviceError);
        TraceModel trace = TraceModelTestBuilder.aTrace().build();

        TracePersistenceException thrown = assertThrows(TracePersistenceException.class,
                () -> traceDynamoDbAdapter.saveTrace(trace, pendingChange));

        assertEquals(PERSISTENCE_ERROR_MESSAGE, thrown.getMessage());
        assertTrue(thrown.getCause() instanceof DynamoDbException);
    }
}
