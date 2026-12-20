package com.careerflow.aigeneration.client;

import com.careerflow.common.client.InternalClientHeaders;
import com.careerflow.common.client.ServiceWebClientFactory;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.ExchangeFunction;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class AiGenerationClientsTest {

    @Test
    void profileAndJobClientsReadRemotePayloads() {
        UUID id = UUID.randomUUID();
        WebClient webClient = jsonClient("""
                {"id":"%s","fullName":"Jane","professionalTitle":"Engineer","email":"jane@example.com","phone":null,"location":"Austin","summary":null,"skills":[],"experiences":[]}
                """.formatted(id));

        ProfileResponse profile = new ProfileClient(webClient).getProfile(id);
        assertThat(profile.fullName()).isEqualTo("Jane");

        WebClient jobClient = jsonClient("""
                {"id":"%s","title":"Java","companyName":"CareerFlow","location":"Austin","employmentType":"FULL_TIME","salaryMin":null,"salaryMax":null,"currency":"USD","remote":true,"description":"Role","skills":[]}
                """.formatted(id));
        assertThat(new JobClient(jobClient).getJob(id).title()).isEqualTo("Java");
    }

    @Test
    void serviceClientConfigCreatesNamedClients() {
        ServiceClientConfig config = new ServiceClientConfig();
        ServiceWebClientFactory factory = new ServiceWebClientFactory(new InternalClientHeaders("key"));

        assertThat(config.profileWebClient("http://localhost:8081", factory)).isNotNull();
        assertThat(config.jobWebClient("http://localhost:8082", factory)).isNotNull();
        assertThat(config.documentWebClient("http://localhost:8085", factory)).isNotNull();
    }

    private static WebClient jsonClient(String body) {
        ExchangeFunction exchange = request -> Mono.just(ClientResponse.create(HttpStatus.OK)
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .body(body)
                .build());
        return WebClient.builder().exchangeFunction(exchange).build();
    }
}
