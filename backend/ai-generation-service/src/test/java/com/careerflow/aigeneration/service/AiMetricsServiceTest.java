package com.careerflow.aigeneration.service;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AiMetricsServiceTest {

    @Test
    void recordsRequestSuccessAndFallbackCounters() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        AiMetricsService service = new AiMetricsService(registry);

        service.recordRequest("RESUME");
        service.recordSuccess("RESUME", "AI", "gpt-4o-mini");
        service.recordFallback("COVER_LETTER", "Timeout");

        assertThat(registry.counter("ai_generation_requests_total", "document_type", "RESUME").count()).isEqualTo(1);
        assertThat(registry.counter("ai_generation_success_total", "document_type", "RESUME", "mode", "AI", "model", "gpt-4o-mini").count())
                .isEqualTo(1);
        assertThat(registry.counter("ai_generation_fallback_total", "document_type", "COVER_LETTER", "reason", "Timeout").count())
                .isEqualTo(1);
    }
}
