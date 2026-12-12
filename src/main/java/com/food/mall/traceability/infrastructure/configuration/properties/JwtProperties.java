package com.food.mall.traceability.infrastructure.configuration.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

// values come from the "security.jwt" block of application.yml
@ConfigurationProperties(prefix = "security.jwt")
public record JwtProperties(String secret) {}
