package com.food.mall.traceability.infrastructure.configuration.security;

import com.food.mall.traceability.infrastructure.configuration.properties.JwtProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.util.Base64;

@Configuration
@EnableConfigurationProperties(JwtProperties.class)
public class JwtConfig {

    // same Base64 secret as food_mall_users (env JWT_SECRET)
    @Bean
    public SecretKey jwtSecretKey(JwtProperties jwtProperties) {
        return new SecretKeySpec(Base64.getDecoder().decode(jwtProperties.secret()), JwtSigningAlgorithm.JCA_NAME);
    }

    // validates the signature and the expiration of the token issued by food_mall_users
    @Bean
    public JwtDecoder jwtDecoder(SecretKey jwtSecretKey) {
        return NimbusJwtDecoder.withSecretKey(jwtSecretKey)
                .macAlgorithm(JwtSigningAlgorithm.ALGORITHM)
                .build();
    }
}
