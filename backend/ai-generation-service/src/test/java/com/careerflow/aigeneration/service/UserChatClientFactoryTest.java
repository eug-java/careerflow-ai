package com.careerflow.aigeneration.service;

import com.careerflow.aigeneration.entity.AiCredentialEntity;
import com.careerflow.aigeneration.repository.AiCredentialRepository;
import com.careerflow.common.security.CredentialEncryptor;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class UserChatClientFactoryTest {

    private final AiCredentialRepository repository = mock(AiCredentialRepository.class);
    private final CredentialEncryptor encryptor = new CredentialEncryptor("0123456789abcdef0123456789abcdef");

    @Test
    void resolveCredentialsUsesStoredKeyAndDefaultModelWhenBlank() {
        UUID userId = UUID.randomUUID();
        when(repository.findByOwnerId(userId)).thenReturn(Optional.of(new AiCredentialEntity(
                UUID.randomUUID(), userId, "openai", encryptor.encrypt("sk-user"), "  "
        )));
        UserChatClientFactory factory = new UserChatClientFactory(repository, encryptor, "");

        UserChatClientFactory.ResolvedCredentials credentials = factory.resolveCredentials(userId);

        assertThat(credentials.apiKey()).isEqualTo("sk-user");
        assertThat(credentials.model()).isEqualTo("gpt-4o-mini");
        assertThat(factory.resolveModel(userId)).isEqualTo("gpt-4o-mini");
        assertThat(factory.forUser(userId)).isNotNull();
    }

    @Test
    void resolveCredentialsFallsBackToConfiguredKey() {
        UUID userId = UUID.randomUUID();
        when(repository.findByOwnerId(userId)).thenReturn(Optional.empty());
        UserChatClientFactory factory = new UserChatClientFactory(repository, encryptor, "sk-fallback");

        assertThat(factory.resolveCredentials(userId).apiKey()).isEqualTo("sk-fallback");
        assertThat(factory.resolveModel(userId)).isEqualTo("gpt-4o-mini");
        assertThat(factory.forApiKey("sk-fallback", " gpt-4o ")).isNotNull();
    }

    @Test
    void resolveCredentialsFailsWhenNoKeyIsConfigured() {
        UUID userId = UUID.randomUUID();
        when(repository.findByOwnerId(userId)).thenReturn(Optional.empty());
        UserChatClientFactory factory = new UserChatClientFactory(repository, encryptor, " ");

        assertThatThrownBy(() -> factory.resolveCredentials(userId))
                .isInstanceOf(AiCredentialsNotConfiguredException.class);
    }

    @Test
    void resolveCredentialsTreatsNullFallbackAndNullModelsAsDefaults() {
        UUID userId = UUID.randomUUID();
        when(repository.findByOwnerId(userId)).thenReturn(Optional.empty());
        UserChatClientFactory missingFallback = new UserChatClientFactory(repository, encryptor, null);
        assertThatThrownBy(() -> missingFallback.resolveCredentials(userId))
                .isInstanceOf(AiCredentialsNotConfiguredException.class);

        when(repository.findByOwnerId(userId)).thenReturn(Optional.of(new AiCredentialEntity(
                UUID.randomUUID(), userId, "openai", encryptor.encrypt("sk-user"), null
        )));
        UserChatClientFactory factory = new UserChatClientFactory(repository, encryptor, "sk-fallback");
        assertThat(factory.resolveCredentials(userId).model()).isEqualTo("gpt-4o-mini");
        assertThat(factory.resolveModel(userId)).isEqualTo("gpt-4o-mini");
        assertThat(factory.forApiKey("sk-user", null)).isNotNull();
    }
}
