package com.food.mall.traceability.infrastructure.configuration.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;

class SecurityConfigTest {

    private final SecurityConfig securityConfig = new SecurityConfig();

    @Test
    void jwtAuthenticationConverterShouldMapTheRoleClaimToRolePrefixedAuthority() {
        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "HS256")
                .subject("12")
                .claim(SecurityConfig.ROLE_CLAIM, "CLIENT")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(60))
                .build();

        var authentication = securityConfig.jwtAuthenticationConverter().convert(jwt);

        // hasRole('CLIENT') looks for ROLE_CLIENT; the name stays as the sub (user id)
        assertThat(authentication.getAuthorities()).extracting(GrantedAuthority::getAuthority).contains("ROLE_CLIENT");
        assertEquals("12", authentication.getName());
    }
}
