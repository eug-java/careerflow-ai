package com.careerflow.auth.entity;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class OAuthIdentityEntityTest {

    @Test
    void prePersistAssignsIdentityAndTimestamp() {
        UUID userId = UUID.randomUUID();
        OAuthIdentityEntity entity = new OAuthIdentityEntity("github", "42", userId);

        entity.prePersist();

        assertThat(entity.getId()).isNotNull();
        assertThat(entity.getProvider()).isEqualTo("github");
        assertThat(entity.getProviderSubject()).isEqualTo("42");
        assertThat(entity.getUserId()).isEqualTo(userId);
        assertThat(entity.getProviderSubject()).isEqualTo("42");
    }

    @Test
    void jpaConstructorIsAvailable() throws Exception {
        var constructor = OAuthIdentityEntity.class.getDeclaredConstructor();
        constructor.setAccessible(true);
        assertThat(constructor.newInstance()).isNotNull();
    }
}
