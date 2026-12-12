package com.food.mall.traceability.infrastructure.configuration.security;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;

// single place to define the JWT signing algorithm (must match food_mall_users)
public final class JwtSigningAlgorithm {

    // JWT name, used by the decoder to accept only this algorithm
    public static final MacAlgorithm ALGORITHM = MacAlgorithm.HS256;

    // Java (JCA) name of the same algorithm, used to build the SecretKey
    public static final String JCA_NAME = switch (ALGORITHM) {
        case HS256 -> "HmacSHA256";
        case HS384 -> "HmacSHA384";
        case HS512 -> "HmacSHA512";
    };

    private JwtSigningAlgorithm() {
    }
}
