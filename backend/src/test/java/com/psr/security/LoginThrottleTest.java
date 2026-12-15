package com.psr.security;

import static org.assertj.core.api.Assertions.assertThat;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class LoginThrottleTest {
    @Test
    void limitsRepeatedFailuresAndResetsAccountAfterSuccess() {
        var limiter = new LoginThrottle(true, Clock.fixed(Instant.EPOCH, ZoneOffset.UTC));
        for (int i = 0; i < 8; i++) limiter.failed("127.0.0.1", "account");
        assertThat(limiter.blocked("127.0.0.1", "ACCOUNT")).isTrue();
        assertThat(limiter.blocked("127.0.0.2", "account")).isFalse();
        limiter.succeeded("127.0.0.1", "account");
        assertThat(limiter.blocked("127.0.0.1", "account")).isFalse();
    }
}
