package com.careerflow.email.client;

import com.careerflow.email.security.JwtTokenProvider;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.ExchangeFunction;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DocumentClientTest {

    @Test
    void downloadAndFileNameUseBearerToken() {
        JwtTokenProvider jwtTokenProvider = mock(JwtTokenProvider.class);
        when(jwtTokenProvider.currentBearerToken()).thenReturn("jwt");
        AtomicInteger calls = new AtomicInteger();
        ExchangeFunction exchange = request -> {
            assertThat(request.headers().getFirst(HttpHeaders.AUTHORIZATION)).isEqualTo("Bearer jwt");
            if (calls.getAndIncrement() == 0) {
                return Mono.just(ClientResponse.create(HttpStatus.OK)
                        .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_PDF_VALUE)
                        .body("%PDF")
                        .build());
            }
            return Mono.just(ClientResponse.create(HttpStatus.OK)
                    .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                    .body("{\"fileName\":\"resume.md\"}")
                    .build());
        };
        DocumentClient client = new DocumentClient(WebClient.builder().exchangeFunction(exchange).build(), jwtTokenProvider);
        UUID documentId = UUID.randomUUID();

        assertThat(new String(client.downloadPdf(documentId))).isEqualTo("%PDF");
        assertThat(client.fetchFileName(documentId)).isEqualTo("resume.md");
    }

    @Test
    void publicConstructorBuildsClient() {
        assertThat(new DocumentClient("http://localhost:8085", mock(JwtTokenProvider.class))).isNotNull();
    }
}
