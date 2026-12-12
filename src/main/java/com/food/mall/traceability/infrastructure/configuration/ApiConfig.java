package com.food.mall.traceability.infrastructure.configuration;

import com.food.mall.traceability.domain.api.ITraceServicePort;
import com.food.mall.traceability.domain.commonutil.DateUtil;
import com.food.mall.traceability.domain.spi.persistence.ITracePersistencePort;
import com.food.mall.traceability.domain.spi.security.IAuthenticatedUserPort;
import com.food.mall.traceability.domain.usecase.TraceUseCase;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

@Configuration
public class ApiConfig {

    private static final ZoneId ZONE_ID = ZoneId.of("America/Bogota");

    @Bean
    public ITraceServicePort traceUseCase(ITracePersistencePort tracePersistence,
                                          IAuthenticatedUserPort authenticatedUser, DateUtil dateUtil) {
        return new TraceUseCase(tracePersistence, authenticatedUser, dateUtil);
    }

    @Bean
    public Clock clock() {
        return Clock.system(ZONE_ID);
    }

    @Bean
    public DateUtil dateUtil(Clock clock) {
        return new DateUtil(clock);
    }
}
