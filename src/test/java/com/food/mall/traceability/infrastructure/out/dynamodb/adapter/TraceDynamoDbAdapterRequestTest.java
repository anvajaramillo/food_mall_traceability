package com.food.mall.traceability.infrastructure.out.dynamodb.adapter;

import com.food.mall.traceability.domain.model.StatusChangeModel;
import com.food.mall.traceability.domain.model.TraceModel;
import com.food.mall.traceability.domain.model.builder.StatusChangeModelTestBuilder;
import com.food.mall.traceability.domain.model.builder.TraceModelTestBuilder;
import com.food.mall.traceability.domain.usecase.TraceUseCase;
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
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryResponse;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemResponse;

import java.time.ZoneOffset;
import java.time.ZonedDateTime;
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
    private static final Long RESTAURANT_ID = 3L;
    private static final Long CLIENT_ID = 12L;
    private static final Long EMPLOYEE_ID = 7L;
    private static final ZonedDateTime TO = StatusChangeModelTestBuilder.DATE_TIME;
    private static final ZonedDateTime FROM = TO.minusHours(24);
    // TO and FROM with the text format stored in DynamoDB
    private static final String TO_TEXT = StatusChangeEntityTestBuilder.DATE_TIME;
    private static final String FROM_TEXT = "2026-12-10T15:00:15.123456000-05:00[America/Bogota]";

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
        // food_mall_square only sends endAt on READY
        StatusChangeModel readyChange = StatusChangeModelTestBuilder.aStatusChange()
                .withStatus(TraceUseCase.READY_STATUS).build();

        TraceEntity expected = TraceEntityTestBuilder.aDeliveredTraceEntity().build();

        UpdateItemRequest request = saveAndCapture(TraceModelTestBuilder.aReadyTrace().build(), readyChange);

        assertEquals(number(expected.getEmployeeId()), valueOf(request, "employeeId"));
        assertEquals(AttributeValue.fromS(expected.getEndAt()), valueOf(request, "endAt"));
    }

    @Test
    void saveTraceShouldKeepTheFirstEndAtWithIfNotExists() {
        // if READY arrives again (e.g. a retry) the first endAt must be kept
        StatusChangeModel readyChange = StatusChangeModelTestBuilder.aStatusChange()
                .withStatus(TraceUseCase.READY_STATUS).build();

        UpdateItemRequest request = saveAndCapture(TraceModelTestBuilder.aReadyTrace().build(), readyChange);

        String endAt = nameOf(request, "endAt");
        assertTrue(request.updateExpression().contains(endAt + " = if_not_exists(" + endAt + ", "));
    }

    // ---------- queries ----------

    // Prepares the low-level client to answer a query with no items
    private void queryReturnsNothing() {
        // the enhanced client pages with queryPaginator, which calls query() for each page
        when(dynamoDbClient.queryPaginator(any(QueryRequest.class))).thenCallRealMethod();
        when(dynamoDbClient.query(any(QueryRequest.class))).thenReturn(QueryResponse.builder().items(List.of()).build());
    }

    // Query sent to DynamoDB
    private QueryRequest capturedQuery() {
        ArgumentCaptor<QueryRequest> queryCaptor = ArgumentCaptor.forClass(QueryRequest.class);
        verify(dynamoDbClient).query(queryCaptor.capture());
        return queryCaptor.getValue();
    }

    // Placeholder (#name) that the query uses for an attribute
    private static String queryNameOf(QueryRequest request, String attribute) {
        return request.expressionAttributeNames().entrySet().stream()
                .filter(entry -> entry.getValue().equals(attribute))
                .map(Map.Entry::getKey)
                .findFirst()
                .orElseThrow(() -> new AssertionError("The query does not use " + attribute));
    }

    @Test
    void getClientTracesShouldQueryTheClientIndexByRestaurantClientAndWindow() {
        queryReturnsNothing();

        traceDynamoDbAdapter.getClientTraces(RESTAURANT_ID, CLIENT_ID, FROM, TO);

        QueryRequest request = capturedQuery();
        assertEquals(TABLE_NAME, request.tableName());
        assertEquals(TraceEntity.CLIENT_INDEX, request.indexName());
        assertFalse(request.scanIndexForward());
        // multi-attribute key: equals on restaurantId and clientId, range only on the last attribute (initAt)
        assertTrue(request.keyConditionExpression().contains(queryNameOf(request, "restaurantId") + " = "));
        assertTrue(request.keyConditionExpression().contains(queryNameOf(request, "clientId") + " = "));
        assertTrue(request.keyConditionExpression().contains(queryNameOf(request, "initAt") + " BETWEEN "));
        assertTrue(request.expressionAttributeValues().containsValue(number(RESTAURANT_ID)));
        assertTrue(request.expressionAttributeValues().containsValue(number(CLIENT_ID)));
    }

    @Test
    void getRestaurantTracesShouldQueryTheRestaurantIndexByRestaurantAndWindow() {
        queryReturnsNothing();

        traceDynamoDbAdapter.getRestaurantTraces(RESTAURANT_ID, FROM, TO);

        QueryRequest request = capturedQuery();
        assertEquals(TABLE_NAME, request.tableName());
        assertEquals(TraceEntity.RESTAURANT_INDEX, request.indexName());
        assertFalse(request.scanIndexForward());
        assertTrue(request.keyConditionExpression().contains(queryNameOf(request, "restaurantId") + " = "));
        assertTrue(request.keyConditionExpression().contains(queryNameOf(request, "initAt") + " BETWEEN "));
        // restaurant-index has a single sort key: neither the client nor the employee are part of the query
        assertFalse(request.expressionAttributeNames().containsValue("clientId"));
        assertFalse(request.expressionAttributeNames().containsValue("employeeId"));
        assertTrue(request.expressionAttributeValues().containsValue(number(RESTAURANT_ID)));
    }

    @Test
    void getEmployeeTracesShouldQueryTheEmployeeIndexByRestaurantEmployeeAndWindow() {
        queryReturnsNothing();

        traceDynamoDbAdapter.getEmployeeTraces(RESTAURANT_ID, EMPLOYEE_ID, FROM, TO);

        QueryRequest request = capturedQuery();
        assertEquals(TABLE_NAME, request.tableName());
        assertEquals(TraceEntity.EMPLOYEE_INDEX, request.indexName());
        assertFalse(request.scanIndexForward());
        assertTrue(request.keyConditionExpression().contains(queryNameOf(request, "restaurantId") + " = "));
        assertTrue(request.keyConditionExpression().contains(queryNameOf(request, "employeeId") + " = "));
        assertTrue(request.keyConditionExpression().contains(queryNameOf(request, "initAt") + " BETWEEN "));
        assertTrue(request.expressionAttributeValues().containsValue(number(RESTAURANT_ID)));
        assertTrue(request.expressionAttributeValues().containsValue(number(EMPLOYEE_ID)));
    }

    @Test
    void queriesShouldSendTheWindowWithTheStoredDateFormat() {
        queryReturnsNothing();

        // the window arrives in UTC: it is sent with the Bogota text, like the stored initAt
        traceDynamoDbAdapter.getRestaurantTraces(RESTAURANT_ID,
                FROM.withZoneSameInstant(ZoneOffset.UTC), TO.withZoneSameInstant(ZoneOffset.UTC));

        Map<String, AttributeValue> values = capturedQuery().expressionAttributeValues();
        assertTrue(values.containsValue(AttributeValue.fromS(FROM_TEXT)));
        assertTrue(values.containsValue(AttributeValue.fromS(TO_TEXT)));
    }
}
