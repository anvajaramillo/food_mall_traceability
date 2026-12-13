package com.food.mall.traceability.infrastructure.out.dynamodb.adapter;

import com.food.mall.traceability.domain.model.StatusChangeModel;
import com.food.mall.traceability.domain.model.TraceModel;
import com.food.mall.traceability.domain.model.builder.StatusChangeModelTestBuilder;
import com.food.mall.traceability.domain.model.builder.TraceModelTestBuilder;
import com.food.mall.traceability.domain.usecase.TraceUseCase;
import com.food.mall.traceability.infrastructure.out.dynamodb.entity.TraceEntity;
import com.food.mall.traceability.infrastructure.out.dynamodb.entity.builder.StatusChangeEntityTestBuilder;
import com.food.mall.traceability.infrastructure.out.dynamodb.entity.builder.TraceEntityTestBuilder;
import com.food.mall.traceability.infrastructure.out.dynamodb.exception.GetTraceException;
import com.food.mall.traceability.infrastructure.out.dynamodb.exception.TracePersistenceException;
import com.food.mall.traceability.infrastructure.out.dynamodb.mapper.ITraceEntityMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbIndex;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.model.Page;
import software.amazon.awssdk.enhanced.dynamodb.model.QueryEnhancedRequest;
import software.amazon.awssdk.enhanced.dynamodb.model.IgnoreNullsMode;
import software.amazon.awssdk.enhanced.dynamodb.model.UpdateItemEnhancedRequest;
import software.amazon.awssdk.services.dynamodb.model.DynamoDbException;

import java.time.ZonedDateTime;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TraceDynamoDbAdapterTest {

    private static final String SAVE_ERROR_MESSAGE = "No se pudo guardar la trazabilidad del pedido";
    private static final String QUERY_ERROR_MESSAGE = "No se pudo consultar la trazabilidad de los pedidos";
    private static final Long RESTAURANT_ID = 3L;
    private static final Long CLIENT_ID = 12L;
    private static final Long EMPLOYEE_ID = 7L;
    private static final ZonedDateTime TO = StatusChangeModelTestBuilder.DATE_TIME;
    private static final ZonedDateTime FROM = TO.minusHours(24);

    @Mock
    private DynamoDbTable<TraceEntity> traceTable;
    @Mock
    private DynamoDbIndex<TraceEntity> clientIndex;
    @Mock
    private DynamoDbIndex<TraceEntity> restaurantIndex;
    @Mock
    private DynamoDbIndex<TraceEntity> employeeIndex;
    // real mapper: the test checks the entity that really reaches the table
    @Spy
    private ITraceEntityMapper traceEntityMapper = Mappers.getMapper(ITraceEntityMapper.class);
    @InjectMocks
    private TraceDynamoDbAdapter traceDynamoDbAdapter;

    @Captor
    private ArgumentCaptor<UpdateItemEnhancedRequest<TraceEntity>> requestCaptor;

    private static final StatusChangeModel pendingChange = StatusChangeModelTestBuilder.aStatusChange().build();

    // Saves the trace and returns the request sent to the table
    private UpdateItemEnhancedRequest<TraceEntity> saveAndCapture(TraceModel trace, StatusChangeModel statusChange) {
        traceDynamoDbAdapter.saveTrace(trace, statusChange);
        verify(traceTable).updateItem(requestCaptor.capture());
        return requestCaptor.getValue();
    }

    private static Stream<SdkException> sdkExceptions() {
        return Stream.of(
                // error returned by AWS (e.g. table not found, no permissions)
                DynamoDbException.builder().message("Requested resource not found").build(),
                // error of the client itself (e.g. expired SSO session, no network)
                SdkClientException.create("Unable to load credentials"));
    }

    @Test
    void saveTraceShouldSendTheTraceWithOnlyTheNewStatusChange() {
        // the builder trace already has a PENDING entry in its history: only the new change is sent
        TraceEntity expected = TraceEntityTestBuilder.aTraceEntity().build();

        TraceEntity result = saveAndCapture(TraceModelTestBuilder.aTrace().build(), pendingChange).item();

        assertThat(result).usingRecursiveComparison().isEqualTo(expected);
    }

    @Test
    void saveTraceShouldSendEmployeeAndEndAtWhenTheyArrive() {
        // food_mall_square only sends endAt on READY
        StatusChangeModel readyChange = StatusChangeModelTestBuilder.aStatusChange()
                .withStatus(TraceUseCase.READY_STATUS).build();
        TraceEntity expected = TraceEntityTestBuilder.aDeliveredTraceEntity()
                .withHistory(List.of(StatusChangeEntityTestBuilder.aStatusChangeEntity()
                        .withStatus(TraceUseCase.READY_STATUS).build()))
                .build();

        TraceEntity result = saveAndCapture(TraceModelTestBuilder.aReadyTrace().build(), readyChange).item();

        assertThat(result).usingRecursiveComparison().isEqualTo(expected);
    }

    @Test
    void saveTraceShouldIgnoreNullsSoTheyDoNotEraseStoredValues() {
        UpdateItemEnhancedRequest<TraceEntity> request = saveAndCapture(TraceModelTestBuilder.aTrace().build(),
                pendingChange);

        // with ignoreNulls a null employeeId or endAt is skipped instead of removed
        assertEquals(IgnoreNullsMode.SCALAR_ONLY, request.ignoreNullsMode());
    }

    @Test
    void saveTraceShouldNotUseConditionSoItCreatesOrUpdatesTheItem() {
        UpdateItemEnhancedRequest<TraceEntity> request = saveAndCapture(TraceModelTestBuilder.aTrace().build(),
                pendingChange);

        assertNull(request.conditionExpression());
    }

    @Test
    void saveTraceShouldUseTheMapperForTheTraceAndTheStatusChange() {
        TraceModel trace = TraceModelTestBuilder.aTrace().build();

        traceDynamoDbAdapter.saveTrace(trace, pendingChange);

        verify(traceEntityMapper).toEntity(trace);
        verify(traceEntityMapper).toEntity(pendingChange);
    }

    @ParameterizedTest
    @MethodSource("sdkExceptions")
    void saveTraceShouldThrowTracePersistenceExceptionWhenDynamoDbFails(SdkException sdkException) {
        TraceModel trace = TraceModelTestBuilder.aTrace().build();
        when(traceTable.updateItem(any(UpdateItemEnhancedRequest.class))).thenThrow(sdkException);

        TracePersistenceException exception = assertThrows(TracePersistenceException.class,
                () -> traceDynamoDbAdapter.saveTrace(trace, pendingChange));

        assertEquals(SAVE_ERROR_MESSAGE, exception.getMessage());
        assertSame(sdkException, exception.getCause());
    }

    // ---------- getClientTraces ----------

    // index that answers the query with the given pages
    @SafeVarargs
    private void indexReturns(Page<TraceEntity>... pages) {
        indexReturns(TraceEntity.CLIENT_INDEX, clientIndex, pages);
    }

    @SafeVarargs
    private void indexReturns(String indexName, DynamoDbIndex<TraceEntity> index, Page<TraceEntity>... pages) {
        when(traceTable.index(indexName)).thenReturn(index);
        when(index.query(any(QueryEnhancedRequest.class))).thenReturn(() -> List.of(pages).iterator());
    }

    // Query sent to the given index
    private QueryEnhancedRequest queryOf(DynamoDbIndex<TraceEntity> index) {
        ArgumentCaptor<QueryEnhancedRequest> queryCaptor = ArgumentCaptor.forClass(QueryEnhancedRequest.class);
        verify(index).query(queryCaptor.capture());
        return queryCaptor.getValue();
    }

    @Test
    void getClientTracesShouldQueryTheClientIndexNewestFirst() {
        indexReturns(Page.create(List.of()));

        traceDynamoDbAdapter.getClientTraces(RESTAURANT_ID, CLIENT_ID, FROM, TO);

        verify(traceTable).index(TraceEntity.CLIENT_INDEX);
        ArgumentCaptor<QueryEnhancedRequest> queryCaptor = ArgumentCaptor.forClass(QueryEnhancedRequest.class);
        verify(clientIndex).query(queryCaptor.capture());
        assertEquals(Boolean.FALSE, queryCaptor.getValue().scanIndexForward());
    }

    @Test
    void getClientTracesShouldReturnTheTracesOfAllThePages() {
        indexReturns(
                Page.create(List.of(TraceEntityTestBuilder.aTraceEntity().withOrderId(3L).build(),
                        TraceEntityTestBuilder.aTraceEntity().withOrderId(2L).build())),
                Page.create(List.of(TraceEntityTestBuilder.aDeliveredTraceEntity().build())));
        List<TraceModel> expected = List.of(
                TraceModelTestBuilder.aTrace().withOrderId(3L).build(),
                TraceModelTestBuilder.aTrace().withOrderId(2L).build(),
                TraceModelTestBuilder.aStoredDeliveredTrace().build());

        List<TraceModel> result = traceDynamoDbAdapter.getClientTraces(RESTAURANT_ID, CLIENT_ID, FROM, TO);

        assertThat(result).usingRecursiveComparison().isEqualTo(expected);
    }

    @Test
    void getClientTracesShouldReturnAnEmptyListWhenThereAreNoTraces() {
        indexReturns(Page.create(List.of()));

        assertTrue(traceDynamoDbAdapter.getClientTraces(RESTAURANT_ID, CLIENT_ID, FROM, TO).isEmpty());
    }

    @ParameterizedTest
    @MethodSource("sdkExceptions")
    void getClientTracesShouldThrowGetTraceExceptionWhenDynamoDbFails(SdkException sdkException) {
        when(traceTable.index(TraceEntity.CLIENT_INDEX)).thenReturn(clientIndex);
        when(clientIndex.query(any(QueryEnhancedRequest.class))).thenThrow(sdkException);

        GetTraceException exception = assertThrows(GetTraceException.class,
                () -> traceDynamoDbAdapter.getClientTraces(RESTAURANT_ID, CLIENT_ID, FROM, TO));

        assertEquals(QUERY_ERROR_MESSAGE, exception.getMessage());
        assertSame(sdkException, exception.getCause());
    }

    // ---------- getRestaurantTraces ----------

    @Test
    void getRestaurantTracesShouldQueryTheRestaurantIndexNewestFirst() {
        indexReturns(TraceEntity.RESTAURANT_INDEX, restaurantIndex, Page.create(List.of()));

        traceDynamoDbAdapter.getRestaurantTraces(RESTAURANT_ID, FROM, TO);

        verify(traceTable).index(TraceEntity.RESTAURANT_INDEX);
        assertEquals(Boolean.FALSE, queryOf(restaurantIndex).scanIndexForward());
    }

    @Test
    void getRestaurantTracesShouldReturnTheTracesOfAllThePages() {
        indexReturns(TraceEntity.RESTAURANT_INDEX, restaurantIndex,
                Page.create(List.of(TraceEntityTestBuilder.aTraceEntity().withOrderId(2L).build())),
                Page.create(List.of(TraceEntityTestBuilder.aDeliveredTraceEntity().build())));
        List<TraceModel> expected = List.of(
                TraceModelTestBuilder.aTrace().withOrderId(2L).build(),
                TraceModelTestBuilder.aStoredDeliveredTrace().build());

        List<TraceModel> result = traceDynamoDbAdapter.getRestaurantTraces(RESTAURANT_ID, FROM, TO);

        assertThat(result).usingRecursiveComparison().isEqualTo(expected);
    }

    @Test
    void getRestaurantTracesShouldReturnAnEmptyListWhenThereAreNoTraces() {
        indexReturns(TraceEntity.RESTAURANT_INDEX, restaurantIndex, Page.create(List.of()));

        assertTrue(traceDynamoDbAdapter.getRestaurantTraces(RESTAURANT_ID, FROM, TO).isEmpty());
    }

    @ParameterizedTest
    @MethodSource("sdkExceptions")
    void getRestaurantTracesShouldThrowGetTraceExceptionWhenDynamoDbFails(SdkException sdkException) {
        when(traceTable.index(TraceEntity.RESTAURANT_INDEX)).thenReturn(restaurantIndex);
        when(restaurantIndex.query(any(QueryEnhancedRequest.class))).thenThrow(sdkException);

        GetTraceException exception = assertThrows(GetTraceException.class,
                () -> traceDynamoDbAdapter.getRestaurantTraces(RESTAURANT_ID, FROM, TO));

        assertEquals(QUERY_ERROR_MESSAGE, exception.getMessage());
        assertSame(sdkException, exception.getCause());
    }

    // ---------- getEmployeeTraces ----------

    @Test
    void getEmployeeTracesShouldQueryTheEmployeeIndexNewestFirst() {
        indexReturns(TraceEntity.EMPLOYEE_INDEX, employeeIndex, Page.create(List.of()));

        traceDynamoDbAdapter.getEmployeeTraces(RESTAURANT_ID, EMPLOYEE_ID, FROM, TO);

        verify(traceTable).index(TraceEntity.EMPLOYEE_INDEX);
        assertEquals(Boolean.FALSE, queryOf(employeeIndex).scanIndexForward());
    }

    @Test
    void getEmployeeTracesShouldReturnTheTracesOfAllThePages() {
        indexReturns(TraceEntity.EMPLOYEE_INDEX, employeeIndex,
                Page.create(List.of(TraceEntityTestBuilder.anInPreparationTraceEntity().withOrderId(2L).build())),
                Page.create(List.of(TraceEntityTestBuilder.aDeliveredTraceEntity().build())));
        List<TraceModel> expected = List.of(
                TraceModelTestBuilder.anInPreparationTrace().withOrderId(2L).build(),
                TraceModelTestBuilder.aStoredDeliveredTrace().build());

        List<TraceModel> result = traceDynamoDbAdapter.getEmployeeTraces(RESTAURANT_ID, EMPLOYEE_ID, FROM, TO);

        assertThat(result).usingRecursiveComparison().isEqualTo(expected);
    }

    @Test
    void getEmployeeTracesShouldReturnAnEmptyListWhenThereAreNoTraces() {
        indexReturns(TraceEntity.EMPLOYEE_INDEX, employeeIndex, Page.create(List.of()));

        assertTrue(traceDynamoDbAdapter.getEmployeeTraces(RESTAURANT_ID, EMPLOYEE_ID, FROM, TO).isEmpty());
    }

    @ParameterizedTest
    @MethodSource("sdkExceptions")
    void getEmployeeTracesShouldThrowGetTraceExceptionWhenDynamoDbFails(SdkException sdkException) {
        when(traceTable.index(TraceEntity.EMPLOYEE_INDEX)).thenReturn(employeeIndex);
        when(employeeIndex.query(any(QueryEnhancedRequest.class))).thenThrow(sdkException);

        GetTraceException exception = assertThrows(GetTraceException.class,
                () -> traceDynamoDbAdapter.getEmployeeTraces(RESTAURANT_ID, EMPLOYEE_ID, FROM, TO));

        assertEquals(QUERY_ERROR_MESSAGE, exception.getMessage());
        assertSame(sdkException, exception.getCause());
    }
}
