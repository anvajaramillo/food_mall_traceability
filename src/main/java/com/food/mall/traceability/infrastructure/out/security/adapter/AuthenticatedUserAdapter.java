package com.food.mall.traceability.infrastructure.out.security.adapter;

import com.food.mall.traceability.domain.spi.security.IAuthenticatedUserPort;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class AuthenticatedUserAdapter implements IAuthenticatedUserPort {

    // with a JWT the authentication name is the "sub" claim, which food_mall_users fills with the user id
    @Override
    public Long getAuthenticatedUserId() {
        return Long.valueOf(SecurityContextHolder.getContext().getAuthentication().getName());
    }
}
