package com.food.mall.traceability.infrastructure.out.dynamodb.adapter;

import com.food.mall.traceability.domain.model.StatusChangeModel;
import com.food.mall.traceability.domain.model.TraceModel;
import com.food.mall.traceability.domain.model.builder.StatusChangeModelTestBuilder;
import com.food.mall.traceability.domain.model.builder.TraceModelTestBuilder;
import com.food.mall.traceability.infrastructure.out.dynamodb.entity.TraceEntity;
import com.food.mall.traceability.infrastructure.out.dynamodb.entity.builder.StatusChangeEntityTestBuilder;
import com.food.mall.traceability.infrastructure.out.dynamodb.entity.builder.TraceEntityTestBuilder;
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
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.model.IgnoreNullsMode;
import software.amazon.awssdk.enhanced.dynamodb.model.UpdateItemEnhancedRequest;
import software.amazon.awssdk.services.dynamodb.model.DynamoDbException;

import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TraceDynamoDbAdapterTest {

    private static final String PERSISTENCE_ERROR_MESSAGE = "No se pudo guardar la trazabilidad del pedido";
    private static final String DELIVERED = "DELIVERED";

    @Mock
    private DynamoDbTable<TraceEntity> traceTable;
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
        StatusChangeModel deliveredChange = StatusChangeModelTestBuilder.aStatusChange().withStatus(DELIVERED).build();
        TraceEntity expected = TraceEntityTestBuilder.aDeliveredTraceEntity()
                .withHistory(List.of(StatusChangeEntityTestBuilder.aStatusChangeEntity().withStatus(DELIVERED).build()))
                .build();

        TraceEntity result = saveAndCapture(TraceModelTestBuilder.aDeliveredTrace().build(), deliveredChange).item();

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

        assertEquals(PERSISTENCE_ERROR_MESSAGE, exception.getMessage());
        assertSame(sdkException, exception.getCause());
    }
}
