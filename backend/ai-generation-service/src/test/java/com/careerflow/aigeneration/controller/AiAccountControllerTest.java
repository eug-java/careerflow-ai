package com.careerflow.aigeneration.controller;

import com.careerflow.aigeneration.dto.AiAccountResponse;
import com.careerflow.aigeneration.dto.AiConnectionTestResponse;
import com.careerflow.aigeneration.dto.UpsertAiAccountRequest;
import com.careerflow.aigeneration.service.AiCredentialService;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AiAccountControllerTest {

    private final AiCredentialService service = mock(AiCredentialService.class);
    private final AiAccountController controller = new AiAccountController(service);

    @Test
    void delegatesAccountOperations() {
        AiAccountResponse account = new AiAccountResponse("openai", "gpt-4o-mini", "sk-...key", null, true);
        UpsertAiAccountRequest request = new UpsertAiAccountRequest("sk-live-test-key", "openai", "gpt-4o-mini");
        when(service.getAccount()).thenReturn(account);
        when(service.upsertAccount(request)).thenReturn(account);
        when(service.testConnection(request)).thenReturn(new AiConnectionTestResponse(true, "ok"));

        assertThat(controller.getAccount()).isEqualTo(account);
        assertThat(controller.upsertAccount(request)).isEqualTo(account);
        assertThat(controller.testConnection(request).success()).isTrue();
        controller.deleteAccount();
        verify(service).deleteAccount();
    }
}
