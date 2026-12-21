package com.careerflow.gateway.security;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient;
import org.springframework.http.HttpMethod;
import org.springframework.test.web.reactive.server.WebTestClient;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "careerflow.jwt.secret=change-me-change-me-change-me-change-me"
)
@AutoConfigureWebTestClient
class GatewaySecurityFilterChainTest {

    @Autowired
    private WebTestClient webTestClient;

    @Test
    void publicRoutesAreOpenAndApiRequiresAuthentication() {
        webTestClient.get().uri("/actuator/health").exchange().expectStatus().isOk();
        webTestClient.method(HttpMethod.OPTIONS).uri("/api/v1/profiles").exchange()
                .expectStatus().value(status -> org.assertj.core.api.Assertions.assertThat(status).isNotEqualTo(401));
        webTestClient.get().uri("/api/v1/profiles").exchange().expectStatus().isUnauthorized();
    }
}
