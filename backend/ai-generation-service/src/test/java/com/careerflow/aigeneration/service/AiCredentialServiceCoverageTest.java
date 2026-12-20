package com.careerflow.aigeneration.service;

import com.careerflow.aigeneration.dto.UpsertAiAccountRequest;
import com.careerflow.aigeneration.entity.AiCredentialEntity;
import com.careerflow.aigeneration.repository.AiCredentialRepository;
import com.careerflow.common.security.CredentialEncryptor;
import com.careerflow.common.test.TestAuthSupport;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AiCredentialServiceCoverageTest {

    @AfterEach
    void tearDown() {
        TestAuthSupport.clear();
    }

    @Test
    void coversUpdateDeleteDefaultsAndFailedConnection() {
        UUID ownerId = TestAuthSupport.authenticateTestUser();
        AiCredentialRepository repository = mock(AiCredentialRepository.class);
        CredentialEncryptor encryptor = new CredentialEncryptor("0123456789abcdef0123456789abcdef");
        UserChatClientFactory factory = mock(UserChatClientFactory.class);
        AiCredentialService service = new AiCredentialService(repository, encryptor, factory);

        AiCredentialEntity existing = new AiCredentialEntity(
                UUID.randomUUID(), ownerId, "openai", encryptor.encrypt("sk-old-secret"), "gpt-4o-mini"
        );
        when(repository.findByOwnerId(ownerId)).thenReturn(Optional.of(existing));
        when(repository.save(existing)).thenReturn(existing);

        var updated = service.upsertAccount(new UpsertAiAccountRequest("  short  ", "  ", null));
        assertThat(updated.provider()).isEqualTo("openai");
        assertThat(updated.apiKeyHint()).isEqualTo("****");

        when(repository.findByOwnerId(ownerId)).thenReturn(Optional.of(existing));
        assertThat(service.getAccount().configured()).isTrue();
        service.deleteAccount();
        verify(repository).delete(existing);

        ChatClient chatClient = mock(ChatClient.class);
        when(factory.forApiKey(any(), any())).thenReturn(chatClient);
        when(chatClient.prompt()).thenThrow(new IllegalStateException("invalid key"));

        var failed = service.testConnection(new UpsertAiAccountRequest("sk-live-test-key", "OpenAI", "gpt-4o"));
        assertThat(failed.success()).isFalse();
        assertThat(failed.message()).contains("invalid key");
    }
}
