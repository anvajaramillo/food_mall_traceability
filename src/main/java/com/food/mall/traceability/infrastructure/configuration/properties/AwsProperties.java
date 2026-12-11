package com.food.mall.traceability.infrastructure.configuration.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

// values come from the "aws" block of application.yml
@ConfigurationProperties(prefix = "aws")
public record AwsProperties(String region, String profile, Dynamodb dynamodb) {
    public record Dynamodb(String tracesTable) {}
}