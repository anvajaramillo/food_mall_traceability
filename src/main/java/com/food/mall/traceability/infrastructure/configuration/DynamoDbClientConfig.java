package com.food.mall.traceability.infrastructure.configuration;

import com.food.mall.traceability.infrastructure.configuration.properties.AwsProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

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
}