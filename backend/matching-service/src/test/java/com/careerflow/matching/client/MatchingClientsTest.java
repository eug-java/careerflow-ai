package com.careerflow.matching.client;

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

class MatchingClientsTest {

    @Test
    void clientsReadRemoteProfileAndJob() {
        UUID id = UUID.randomUUID();
        ProfileResponse profile = new ProfileClient(jsonClient("""
                {"id":"%s","fullName":"Jane","professionalTitle":"Engineer","email":"jane@example.com","phone":null,"location":"Austin","locationPreference":"CITY","summary":null,"skills":[],"experiences":[]}
                """.formatted(id))).getProfile(id);
        JobResponse job = new JobClient(jsonClient("""
                {"id":"%s","title":"Java","companyName":"CareerFlow","location":"Austin","employmentType":"FULL_TIME","salaryMin":null,"salaryMax":null,"currency":"USD","remote":true,"description":"Role","skills":[]}
                """.formatted(id))).getJob(id);

        assertThat(profile.fullName()).isEqualTo("Jane");
        assertThat(job.title()).isEqualTo("Java");
    }

    private static WebClient jsonClient(String body) {
        ExchangeFunction exchange = request -> Mono.just(ClientResponse.create(HttpStatus.OK)
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .body(body)
                .build());
        return WebClient.builder().exchangeFunction(exchange).build();
    }
}
