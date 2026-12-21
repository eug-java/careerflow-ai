package com.careerflow.aigeneration.entity;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class AiCredentialEntityTest {

    @Test
    void updateReplacesProviderKeyAndModel() {
        AiCredentialEntity entity = new AiCredentialEntity(
                UUID.randomUUID(), UUID.randomUUID(), "openai", "old", "gpt-4o-mini"
        );

        entity.update("openai", "new", "gpt-4o");

        assertThat(entity.getEncryptedApiKey()).isEqualTo("new");
        assertThat(entity.getPreferredModel()).isEqualTo("gpt-4o");
        assertThat(entity.getProvider()).isEqualTo("openai");
        assertThat(entity.getOwnerId()).isNotNull();
        assertThat(entity.getId()).isNotNull();
        assertThat(entity.getUpdatedAt()).isNotNull();
    }

    @Test
    void jpaConstructorIsAvailable() throws Exception {
        var constructor = AiCredentialEntity.class.getDeclaredConstructor();
        constructor.setAccessible(true);
        assertThat(constructor.newInstance()).isNotNull();
    }
}
