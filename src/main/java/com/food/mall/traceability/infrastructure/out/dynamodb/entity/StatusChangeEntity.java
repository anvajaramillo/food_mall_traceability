package com.food.mall.traceability.infrastructure.out.dynamodb.entity;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbBean;

// each entry of the history list, stored as a map {status, dateTime}
@DynamoDbBean
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class StatusChangeEntity {

    private String status;
    private String dateTime;
}
