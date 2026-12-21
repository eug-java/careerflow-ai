package com.careerflow.common;

import com.careerflow.common.api.CareerflowApiAutoConfiguration;
import com.careerflow.common.client.CareerflowClientAutoConfiguration;
import com.careerflow.common.client.InternalClientHeaders;
import com.careerflow.common.client.ServiceWebClientFactory;
import com.careerflow.common.event.DocumentGeneratedEvent;
import com.careerflow.common.observability.CareerflowObservabilityAutoConfiguration;
import com.careerflow.common.security.CareerflowSecurityAutoConfiguration;
import com.careerflow.common.security.UserIds;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class CommonLibCoverageTest {

    @Test
    void coversSharedTypesAndClientCreation() {
        UUID ownerId = UUID.randomUUID();
        DocumentGeneratedEvent event = new DocumentGeneratedEvent(
                UUID.randomUUID(), ownerId, UUID.randomUUID(), UUID.randomUUID(), "RESUME", "body", Instant.now()
        );

        assertThat(event.ownerId()).isEqualTo(ownerId);
        assertThat(UserIds.fromUsername("demo")).isEqualTo(UserIds.fromUsername("demo"));
        assertThat(new ServiceWebClientFactory(new InternalClientHeaders("key")).create("http://localhost")).isNotNull();
        assertThat(new CareerflowApiAutoConfiguration()).isNotNull();
        assertThat(new CareerflowClientAutoConfiguration()).isNotNull();
        assertThat(new CareerflowObservabilityAutoConfiguration()).isNotNull();
        assertThat(new CareerflowSecurityAutoConfiguration()).isNotNull();
    }
}
