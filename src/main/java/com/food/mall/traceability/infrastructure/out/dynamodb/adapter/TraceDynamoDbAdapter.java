package com.food.mall.traceability.infrastructure.out.dynamodb.adapter;

import com.food.mall.traceability.domain.model.StatusChangeModel;
import com.food.mall.traceability.domain.model.TraceModel;
import com.food.mall.traceability.domain.spi.persistence.ITracePersistencePort;
import com.food.mall.traceability.infrastructure.out.dynamodb.entity.TraceEntity;
import com.food.mall.traceability.infrastructure.out.dynamodb.exception.TracePersistenceException;
import com.food.mall.traceability.infrastructure.out.dynamodb.mapper.ITraceEntityMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.model.IgnoreNullsMode;
import software.amazon.awssdk.enhanced.dynamodb.model.UpdateItemEnhancedRequest;

import java.util.List;

@Component
@RequiredArgsConstructor
public class TraceDynamoDbAdapter implements ITracePersistencePort {

    private static final String PERSISTENCE_ERROR_MESSAGE = "No se pudo guardar la trazabilidad del pedido";

    private final DynamoDbTable<TraceEntity> traceTable;
    private final ITraceEntityMapper traceEntityMapper;

    @Override
    public void saveTrace(TraceModel trace, StatusChangeModel statusChange) {
        TraceEntity entity = traceEntityMapper.toEntity(trace);
        // only the new entry: HistoryAppendExtension appends it to the stored history
        entity.setHistory(List.of(traceEntityMapper.toEntity(statusChange)));

        // updateItem creates the item when the orderId does not exist and updates it when it does,
        // in a single atomic call (initAt keeps its first value thanks to WRITE_IF_NOT_EXISTS)
        UpdateItemEnhancedRequest<TraceEntity> request = UpdateItemEnhancedRequest.builder(TraceEntity.class)
                .item(entity)
                // null fields are skipped instead of removed: employeeId (GSI key) and endAt keep their stored value
                .ignoreNullsMode(IgnoreNullsMode.SCALAR_ONLY)
                .build();
        try {
            traceTable.updateItem(request);
        } catch (SdkException ex) {
            // covers AWS errors and client errors (e.g. expired SSO session, no network)
            throw new TracePersistenceException(PERSISTENCE_ERROR_MESSAGE, ex);
        }
    }
}
