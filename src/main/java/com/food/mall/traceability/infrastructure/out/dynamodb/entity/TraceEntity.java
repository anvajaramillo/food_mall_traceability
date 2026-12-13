package com.food.mall.traceability.infrastructure.out.dynamodb.entity;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import software.amazon.awssdk.enhanced.dynamodb.mapper.Order;
import software.amazon.awssdk.enhanced.dynamodb.mapper.UpdateBehavior;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbBean;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondaryPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondarySortKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbUpdateBehavior;

import java.util.List;

// one item per order in the food_mall_traces table
// the enhanced client reads the annotations from the getters, so the annotated ones are written by hand
// (Lombok skips the getters that already exist)
@DynamoDbBean
@Getter
@Setter
@NoArgsConstructor
public class TraceEntity {

    public static final String CLIENT_INDEX = "client-index";
    public static final String EMPLOYEE_INDEX = "employee-index";
    public static final String RESTAURANT_INDEX = "restaurant-index";

    private Long orderId;
    private Long restaurantId;
    private Long clientId;
    private Long ownerId;
    // key of employee-index: never written as null (the adapter uses ignoreNulls)
    private Long employeeId;

    // dates as text with the fixed format of ITraceEntityMapper, so the sort keys keep the date order
    private String initAt;
    private String endAt;
    // when writing: only the new entries (HistoryAppendExtension appends them)
    // when reading: the full history
    private List<StatusChangeEntity> history;

    @DynamoDbPartitionKey
    public Long getOrderId() {
        return orderId;
    }

    // partition key of the three indexes
    @DynamoDbSecondaryPartitionKey(indexNames = {CLIENT_INDEX, EMPLOYEE_INDEX, RESTAURANT_INDEX})
    public Long getRestaurantId() {
        return restaurantId;
    }

    // client-index sort key: clientId (1st) + initAt (2nd)
    @DynamoDbSecondarySortKey(indexNames = CLIENT_INDEX, order = Order.FIRST)
    public Long getClientId() {
        return clientId;
    }

    // employee-index sort key: employeeId (1st) + initAt (2nd)
    @DynamoDbSecondarySortKey(indexNames = EMPLOYEE_INDEX, order = Order.FIRST)
    public Long getEmployeeId() {
        return employeeId;
    }

    // if_not_exists: the first call sets it and the next ones keep the original value
    // initAt is the only sort key of restaurant-index and the 2nd one of client-index and employee-index
    @DynamoDbUpdateBehavior(UpdateBehavior.WRITE_IF_NOT_EXISTS)
    @DynamoDbSecondarySortKey(indexNames = RESTAURANT_INDEX, order = Order.FIRST)
    @DynamoDbSecondarySortKey(indexNames = {CLIENT_INDEX, EMPLOYEE_INDEX}, order = Order.SECOND)
    public String getInitAt() {
        return initAt;
    }

    @DynamoDbUpdateBehavior(UpdateBehavior.WRITE_IF_NOT_EXISTS)
    public String getEndAt() {
        return endAt;
    }
}
