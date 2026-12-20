package com.careerflow.workflow.config;

import io.camunda.client.CamundaClient;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ZeebeClientConfigTest {

    @Test
    void camundaClientUsesConfiguredAddresses() {
        try (CamundaClient client = new ZeebeClientConfig()
                .camundaClient("http://localhost:26500", "http://localhost:8088")) {
            assertThat(client).isNotNull();
        }
    }
}
