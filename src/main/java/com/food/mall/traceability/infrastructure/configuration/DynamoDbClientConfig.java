package com.food.mall.traceability.infrastructure.configuration;

import com.food.mall.traceability.infrastructure.configuration.properties.AwsProperties;
import com.food.mall.traceability.infrastructure.out.dynamodb.customextension.HistoryAppendExtension;
import com.food.mall.traceability.infrastructure.out.dynamodb.entity.TraceEntity;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;
import software.amazon.awssdk.enhanced.dynamodb.mapper.BeanTableSchemaParams;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

import java.lang.invoke.MethodHandles;

@Configuration
@EnableConfigurationProperties(AwsProperties.class)
public class DynamoDbClientConfig {

    // the default chain checks environment variables first, then the named profile (food-mall)
    // destroyMethod = "close" -> closes the connections to AWS when the app stops
    @Bean(destroyMethod = "close")
    public DynamoDbClient dynamoDbClient(AwsProperties awsProperties) {
        return DynamoDbClient.builder()
                .region(Region.of(awsProperties.region()))
                .credentialsProvider(DefaultCredentialsProvider.builder()
                        .profileName(awsProperties.profile())
                        .build())
                .build();
    }

    // the enhanced client works on top of the low-level client
    // custom extensions replace the default ones (versioned record, atomic counter), which are not used here
    @Bean
    public DynamoDbEnhancedClient dynamoDbEnhancedClient(DynamoDbClient dynamoDbClient) {
        return DynamoDbEnhancedClient.builder()
                .dynamoDbClient(dynamoDbClient)
                .extensions(new HistoryAppendExtension())
                .build();
    }

    // the table schema is built once from the annotations of TraceEntity
    @Bean
    public DynamoDbTable<TraceEntity> traceTable(DynamoDbEnhancedClient dynamoDbEnhancedClient,
                                                 AwsProperties awsProperties) {
        return dynamoDbEnhancedClient.table(awsProperties.dynamodb().tracesTable(),
                TableSchema.fromBean(BeanTableSchemaParams.builder(TraceEntity.class)
                        .lookup(MethodHandles.lookup())
                        .build()));
    }
}
