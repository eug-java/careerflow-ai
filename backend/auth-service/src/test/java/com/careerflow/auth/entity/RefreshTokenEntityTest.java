package com.careerflow.auth.entity;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class RefreshTokenEntityTest {

    @Test
    void storesTokenIdentityAndExpiry() {
        UUID userId = UUID.randomUUID();
        Instant expiresAt = Instant.parse("2026-12-21T00:00:00Z");
        RefreshTokenEntity entity = new RefreshTokenEntity("token", "demo", userId, expiresAt);

        assertThat(entity.getToken()).isEqualTo("token");
        assertThat(entity.getUsername()).isEqualTo("demo");
        assertThat(entity.getUserId()).isEqualTo(userId);
        assertThat(entity.getExpiresAt()).isEqualTo(expiresAt);
    }
}
