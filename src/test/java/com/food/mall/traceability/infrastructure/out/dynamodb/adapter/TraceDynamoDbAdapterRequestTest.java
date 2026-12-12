package com.food.mall.traceability.infrastructure.out.dynamodb.adapter;

import com.food.mall.traceability.domain.model.StatusChangeModel;
import com.food.mall.traceability.domain.model.TraceModel;
import com.food.mall.traceability.domain.model.builder.StatusChangeModelTestBuilder;
import com.food.mall.traceability.domain.model.builder.TraceModelTestBuilder;
import com.food.mall.traceability.infrastructure.out.dynamodb.customextension.HistoryAppendExtension;
import com.food.mall.traceability.infrastructure.out.dynamodb.entity.TraceEntity;
import com.food.mall.traceability.infrastructure.out.dynamodb.entity.builder.StatusChangeEntityTestBuilder;
import com.food.mall.traceability.infrastructure.out.dynamodb.entity.builder.TraceEntityTestBuilder;
import com.food.mall.traceability.infrastructure.out.dynamodb.mapper.ITraceEntityMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemResponse;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// Checks the request that really reaches DynamoDB when the adapter, the entity annotations,
// ignoreNulls and HistoryAppendExtension work together (only the low-level client is mocked)
@ExtendWith(MockitoExtension.class)
class TraceDynamoDbAdapterRequestTest {

    private static final String TABLE_NAME = "food_mall_traces";

    @Mock
    private DynamoDbClient dynamoDbClient;
    @Captor
    private ArgumentCaptor<UpdateItemRequest> requestCaptor;

    private TraceDynamoDbAdapter traceDynamoDbAdapter;

    private static final StatusChangeModel pendingChange = StatusChangeModelTestBuilder.aStatusChange().build();

    @BeforeEach
    void setUp() {
        // same setup as DynamoDbClientConfig, on top of the mocked low-level client
        DynamoDbEnhancedClient enhancedClient = DynamoDbEnhancedClient.builder()
                .dynamoDbClient(dynamoDbClient)
                .extensions(new HistoryAppendExtension())
                .build();
        DynamoDbTable<TraceEntity> traceTable = enhancedClient.table(TABLE_NAME, TableSchema.fromBean(TraceEntity.class));
        traceDynamoDbAdapter = new TraceDynamoDbAdapter(traceTable, Mappers.getMapper(ITraceEntityMapper.class));
    }

    // DynamoDB sends numbers as text inside the "N" type
    private static AttributeValue number(Long value) {
        return AttributeValue.fromN(String.valueOf(value));
    }

    // Saves the trace and returns the request sent to DynamoDB
    private UpdateItemRequest saveAndCapture(TraceModel trace, StatusChangeModel statusChange) {
        when(dynamoDbClient.updateItem(any(UpdateItemRequest.class))).thenReturn(UpdateItemResponse.builder().build());
        traceDynamoDbAdapter.saveTrace(trace, statusChange);
        verify(dynamoDbClient).updateItem(requestCaptor.capture());
        return requestCaptor.getValue();
    }

    // Placeholder (#name) that the request uses for an attribute; the enhanced client chooses its own names
    private static String nameOf(UpdateItemRequest request, String attribute) {
        return request.expressionAttributeNames().entrySet().stream()
                .filter(entry -> entry.getValue().equals(attribute))
                .map(Map.Entry::getKey)
                .findFirst()
                .orElseThrow(() -> new AssertionError("The request does not use " + attribute));
    }

    // Value (:name) sent for an attribute set with "#name = :name" or "if_not_exists(#name, :name)"
    private static AttributeValue valueOf(UpdateItemRequest request, String attribute) {
        return request.expressionAttributeValues().get(nameOf(request, attribute).replace("#", ":"));
    }

    @Test
    void saveTraceShouldUpdateTheItemOfTheOrderInTheTracesTableWithoutCondition() {
        TraceEntity expected = TraceEntityTestBuilder.aTraceEntity().build();

        UpdateItemRequest request = saveAndCapture(TraceModelTestBuilder.aTrace().build(), pendingChange);

        assertEquals(TABLE_NAME, request.tableName());
        assertEquals(Map.of("orderId", number(expected.getOrderId())), request.key());
        // without condition UpdateItem creates the item when it does not exist
        assertNull(request.conditionExpression());
    }

    @Test
    void saveTraceShouldAppendTheHistoryInsteadOfReplacingIt() {
        UpdateItemRequest request = saveAndCapture(TraceModelTestBuilder.aTrace().build(), pendingChange);

        assertTrue(request.updateExpression()
                .contains("#history = list_append(if_not_exists(#history, :emptyHistory), :newChanges)"));
        assertEquals("history", request.expressionAttributeNames().get("#history"));
        assertEquals(AttributeValue.fromL(List.of()), request.expressionAttributeValues().get(":emptyHistory"));
        assertEquals(AttributeValue.fromL(List.of(AttributeValue.fromM(Map.of(
                        "status", AttributeValue.fromS(StatusChangeEntityTestBuilder.STATUS),
                        "dateTime", AttributeValue.fromS(StatusChangeEntityTestBuilder.DATE_TIME))))),
                request.expressionAttributeValues().get(":newChanges"));
    }

    @Test
    void saveTraceShouldSetHistoryOnlyOnce() {
        UpdateItemRequest request = saveAndCapture(TraceModelTestBuilder.aTrace().build(), pendingChange);

        // two actions on the same attribute would be rejected by DynamoDB (overlapping paths)
        long historyNames = request.expressionAttributeNames().values().stream().filter("history"::equals).count();
        assertEquals(1, historyNames);
    }

    @Test
    void saveTraceShouldKeepTheFirstInitAtWithIfNotExists() {
        UpdateItemRequest request = saveAndCapture(TraceModelTestBuilder.aTrace().build(), pendingChange);

        String initAt = nameOf(request, "initAt");
        assertTrue(request.updateExpression().contains(initAt + " = if_not_exists(" + initAt + ", "));
        assertEquals(AttributeValue.fromS(TraceEntityTestBuilder.INIT_AT), valueOf(request, "initAt"));
    }

    @Test
    void saveTraceShouldSetTheIdsAsNumbers() {
        TraceEntity expected = TraceEntityTestBuilder.aTraceEntity().build();

        UpdateItemRequest request = saveAndCapture(TraceModelTestBuilder.aTrace().build(), pendingChange);

        assertEquals(number(expected.getRestaurantId()), valueOf(request, "restaurantId"));
        assertEquals(number(expected.getClientId()), valueOf(request, "clientId"));
        assertEquals(number(expected.getOwnerId()), valueOf(request, "ownerId"));
    }

    @Test
    void saveTraceShouldNotTouchEmployeeAndEndAtWhenTheyAreNull() {
        UpdateItemRequest request = saveAndCapture(TraceModelTestBuilder.aTrace().build(), pendingChange);

        // ignoreNulls: no SET and no REMOVE, so the stored employeeId (GSI key) and endAt are kept
        assertFalse(request.expressionAttributeNames().containsValue("employeeId"));
        assertFalse(request.expressionAttributeNames().containsValue("endAt"));
        assertFalse(request.updateExpression().contains("REMOVE"));
    }

    @Test
    void saveTraceShouldSetEmployeeAndEndAtWhenTheyArrive() {
        StatusChangeModel deliveredChange = StatusChangeModelTestBuilder.aStatusChange().withStatus("DELIVERED").build();

        TraceEntity expected = TraceEntityTestBuilder.aDeliveredTraceEntity().build();

        UpdateItemRequest request = saveAndCapture(TraceModelTestBuilder.aDeliveredTrace().build(), deliveredChange);

        assertEquals(number(expected.getEmployeeId()), valueOf(request, "employeeId"));
        assertEquals(AttributeValue.fromS(expected.getEndAt()), valueOf(request, "endAt"));
    }
}
