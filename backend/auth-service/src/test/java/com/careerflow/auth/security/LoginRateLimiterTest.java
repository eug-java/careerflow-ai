package com.careerflow.auth.security;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LoginRateLimiterTest {

    private final LoginRateLimiter limiter = new LoginRateLimiter();

    @Test
    void checkAllowedShouldRejectAfterTooManyAttempts() {
        for (int attempt = 0; attempt < 10; attempt++) {
            limiter.checkAllowed("demo");
        }

        assertThatThrownBy(() -> limiter.checkAllowed("demo"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Too many login attempts");
    }

    @Test
    void checkAllowedResetsAfterWindowExpires() throws Exception {
        limiter.checkAllowed("demo");
        java.lang.reflect.Field field = LoginRateLimiter.class.getDeclaredField("attempts");
        field.setAccessible(true);
        @SuppressWarnings("unchecked")
        java.util.Map<String, Object> attempts = (java.util.Map<String, Object>) field.get(limiter);
        Object current = attempts.get("demo");
        var constructor = current.getClass().getDeclaredConstructor(int.class, java.time.Instant.class);
        constructor.setAccessible(true);
        attempts.put("demo", constructor.newInstance(10, java.time.Instant.now().minusSeconds(1)));

        limiter.checkAllowed("demo");
    }
}
