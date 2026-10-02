package com.hospitalar.backend.service;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class QrScanRateLimiterTest {
    @Test
    void springSelectsConfiguredConstructor() {
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
            context.register(QrScanRateLimiter.class);
            context.refresh();

            assertThat(context.getBean(QrScanRateLimiter.class)).isNotNull();
        }
    }

    @Test
    void rejectsRequestsAbovePerUserLimit() {
        QrScanRateLimiter limiter = new QrScanRateLimiter(2,
                Clock.fixed(Instant.parse("2026-09-25T20:00:00Z"), ZoneOffset.UTC));
        limiter.requireAllowed("medico.demo");
        limiter.requireAllowed("medico.demo");
        assertThatThrownBy(() -> limiter.requireAllowed("medico.demo"))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("Demasiadas consultas");
        limiter.requireAllowed("otro.medico");
    }
}
