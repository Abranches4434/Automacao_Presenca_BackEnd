package com.automacao.backend.support;

import com.automacao.backend.config.ClockConfig;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.Clock;
import java.time.Instant;

@SpringBootTest
@ActiveProfiles("test")
@Import(IntegrationTestBase.FixedClockConfig.class)
public abstract class IntegrationTestBase {

    @ServiceConnection
    static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16-alpine");

    static {
        postgres.start();
    }

    @TestConfiguration
    static class FixedClockConfig {
        public static final Instant FIXED_INSTANT = Instant.parse("2026-03-23T12:00:00Z");

        @Bean
        @Primary
        Clock testClock() {
            return Clock.fixed(FIXED_INSTANT, ClockConfig.ZONA_PADRAO);
        }
    }
}
