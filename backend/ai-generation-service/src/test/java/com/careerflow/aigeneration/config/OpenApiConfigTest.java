package com.careerflow.aigeneration.config;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class OpenApiConfigTest {

    @Test
    void openApiDescribesGenerationService() {
        var openAPI = new OpenApiConfig().openAPI();

        assertThat(openAPI.getInfo().getTitle()).contains("generation");
        assertThat(openAPI.getInfo().getVersion()).isEqualTo("0.1.0");
    }
}
