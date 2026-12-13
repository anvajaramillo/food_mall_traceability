package com.food.mall.traceability.infrastructure.out.dynamodb.adapter;

import com.food.mall.traceability.domain.model.StatusChangeModel;
import com.food.mall.traceability.domain.model.TraceModel;
import com.food.mall.traceability.domain.spi.persistence.ITracePersistencePort;
import com.food.mall.traceability.infrastructure.out.dynamodb.entity.TraceEntity;
import com.food.mall.traceability.infrastructure.out.dynamodb.exception.GetTraceException;
import com.food.mall.traceability.infrastructure.out.dynamodb.exception.TracePersistenceException;
import com.food.mall.traceability.infrastructure.out.dynamodb.mapper.ITraceEntityMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.Key;
import software.amazon.awssdk.enhanced.dynamodb.model.IgnoreNullsMode;
import software.amazon.awssdk.enhanced.dynamodb.model.QueryConditional;
import software.amazon.awssdk.enhanced.dynamodb.model.QueryEnhancedRequest;
import software.amazon.awssdk.enhanced.dynamodb.model.UpdateItemEnhancedRequest;

import java.time.ZonedDateTime;
import java.util.List;

@Component
@RequiredArgsConstructor
public class TraceDynamoDbAdapter implements ITracePersistencePort {

    private static final String SAVE_ERROR_MESSAGE = "No se pudo guardar la trazabilidad del pedido";
    private static final String QUERY_ERROR_MESSAGE = "No se pudo consultar la trazabilidad de los pedidos";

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
            throw new TracePersistenceException(SAVE_ERROR_MESSAGE, ex);
        }
    }

    @Override
    public List<TraceModel> getClientTraces(Long restaurantId, Long clientId, ZonedDateTime from, ZonedDateTime to) {
        // client-index: restaurantId = :restaurantId AND clientId = :clientId AND initAt BETWEEN :from AND :to
        return queryWindow(TraceEntity.CLIENT_INDEX, restaurantId, clientId, from, to);
    }

    @Override
    public List<TraceModel> getRestaurantTraces(Long restaurantId, ZonedDateTime from, ZonedDateTime to) {
        // restaurant-index: restaurantId = :restaurantId AND initAt BETWEEN :from AND :to
        return queryWindow(TraceEntity.RESTAURANT_INDEX, restaurantId, null, from, to);
    }

    @Override
    public List<TraceModel> getEmployeeTraces(Long restaurantId, Long employeeId, ZonedDateTime from,
                                              ZonedDateTime to) {
        // employee-index: restaurantId = :restaurantId AND employeeId = :employeeId AND initAt BETWEEN :from AND :to
        // (sparse index: orders without employee are not in it)
        return queryWindow(TraceEntity.EMPLOYEE_INDEX, restaurantId, employeeId, from, to);
    }

    // queries an index by restaurant (+ client or employee when given) with initAt in the window, newest first
    // (with multi-attribute keys every sort attribute but the last one must be compared with equals)
    private List<TraceModel> queryWindow(String indexName, Long restaurantId, Long secondKey,
                                         ZonedDateTime from, ZonedDateTime to) {
        QueryEnhancedRequest request = QueryEnhancedRequest.builder()
                .queryConditional(QueryConditional.sortBetween(
                        windowKey(restaurantId, secondKey, from),
                        windowKey(restaurantId, secondKey, to)))
                // newest orders first
                .scanIndexForward(false)
                .build();
        try {
            // the index returns pages of up to 1 MB; the stream goes through all of them
            List<TraceEntity> entities = traceTable.index(indexName).query(request).stream()
                    .flatMap(page -> page.items().stream())
                    .toList();
            return traceEntityMapper.toModelList(entities);
        } catch (SdkException ex) {
            throw new GetTraceException(QUERY_ERROR_MESSAGE, ex);
        }
    }

    // key of one edge of the window: same restaurant (and client or employee), date with the stored text format
    private Key windowKey(Long restaurantId, Long secondKey, ZonedDateTime date) {
        Key.Builder key = Key.builder().partitionValue(restaurantId);
        if (secondKey != null) {
            key.addSortValue(secondKey);
        }
        return key.addSortValue(traceEntityMapper.toText(date)).build();
    }
}
