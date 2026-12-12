package com.food.mall.traceability.infrastructure.out.security.adapter;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AuthenticatedUserAdapterTest {

    private final AuthenticatedUserAdapter authenticatedUserAdapter = new AuthenticatedUserAdapter();

    // the security context is static: it is cleaned so it does not leak into other tests
    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void getAuthenticatedUserIdShouldReturnTheNameOfTheAuthenticationAsLong() {
        // with a JWT the name is the "sub" claim, filled by food_mall_users with the user id
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken("12", null, "ROLE_CLIENT"));

        assertEquals(12L, authenticatedUserAdapter.getAuthenticatedUserId());
    }
}
