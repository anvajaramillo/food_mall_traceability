package com.food.mall.traceability.infrastructure.configuration.security;

import com.food.mall.traceability.infrastructure.configuration.properties.JwtProperties;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtValidationException;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.time.Instant;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtConfigTest {

    private static final String SECRET = "qwPImPaYOtHAUFBQO1PIoTP8C9yLrRIXIdJE7UZqe0s=";
    private static final String OTHER_SECRET = "c2VjcmV0by1kaWZlcmVudGUtZGUtMzItYnl0ZXMtISE=";
    private static final String USER_ID = "7";

    private final JwtConfig jwtConfig = new JwtConfig();
    private final SecretKey secretKey = jwtConfig.jwtSecretKey(new JwtProperties(SECRET));
    private final JwtDecoder jwtDecoder = jwtConfig.jwtDecoder(secretKey);

    @Test
    void decoderShouldAcceptTokenSignedWithTheSharedSecret() {
        String token = tokenSignedWith(secretKey, Instant.now().plusSeconds(60));

        Jwt jwt = jwtDecoder.decode(token);

        assertEquals(USER_ID, jwt.getSubject());
    }

    @Test
    void decoderShouldRejectTokenSignedWithAnotherSecret() {
        SecretKey otherKey = new SecretKeySpec(Base64.getDecoder().decode(OTHER_SECRET), JwtSigningAlgorithm.JCA_NAME);
        String token = tokenSignedWith(otherKey, Instant.now().plusSeconds(60));

        assertThrows(BadJwtException.class, () -> jwtDecoder.decode(token));
    }

    @Test
    void decoderShouldRejectExpiredToken() {
        String token = tokenSignedWith(secretKey, Instant.now().minusSeconds(120));

        assertThrows(JwtValidationException.class, () -> jwtDecoder.decode(token));
    }

    @Test
    void secretKeyShouldUseTheJcaNameOfTheSigningAlgorithm() {
        assertEquals(JwtSigningAlgorithm.JCA_NAME, secretKey.getAlgorithm());
    }

    // builds a token like food_mall_users does: HS256 with the shared secret
    private static String tokenSignedWith(SecretKey key, Instant expiresAt) {
        NimbusJwtEncoder encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(USER_ID)
                .issuedAt(expiresAt.minusSeconds(3600))
                .expiresAt(expiresAt)
                .build();
        JwsHeader header = JwsHeader.with(JwtSigningAlgorithm.ALGORITHM).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }
}
