package com.careerflow.workflow.client;

import com.careerflow.common.client.InternalClientHeaders;
import com.careerflow.common.client.ServiceWebClientFactory;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.ExchangeFunction;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.lang.reflect.Method;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class WorkflowClientsTest {

    @Test
    void profileAndJobClientsCallRemoteEndpoints() {
        ExchangeFunction exchange = request -> Mono.just(ClientResponse.create(HttpStatus.OK).build());
        WebClient webClient = WebClient.builder().exchangeFunction(exchange).build();
        UUID id = UUID.randomUUID();

        new ProfileClient(webClient).assertAccessible(id);
        new JobClient(webClient).assertAccessible(id);
    }

    @Test
    void aiGenerationClientReturnsRemoteContentAndFallback() throws Exception {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        UUID profileId = UUID.randomUUID();
        UUID jobId = UUID.randomUUID();
        UUID ownerId = UUID.randomUUID();
        server.expect(requestTo("http://ai/api/v1/generations/content"))
                .andRespond(withSuccess("""
                        {"profileId":"%s","jobId":"%s","documentType":"RESUME","generationMode":"AI","model":"gpt","content":"hello"}
                        """.formatted(profileId, jobId), MediaType.APPLICATION_JSON));
        AiGenerationClient client = new AiGenerationClient(builder, "http://ai", new InternalClientHeaders("key"));

        GenerateContentResponse response = client.generateContent(profileId, jobId, "RESUME", ownerId);
        assertThat(response.content()).isEqualTo("hello");
        server.verify();

        Method fallback = AiGenerationClient.class.getDeclaredMethod(
                "generateContentFallback", UUID.class, UUID.class, String.class, UUID.class, Throwable.class
        );
        fallback.setAccessible(true);
        GenerateContentResponse fallbackResponse = (GenerateContentResponse) fallback.invoke(
                client, profileId, jobId, "RESUME", ownerId, new IllegalStateException("down")
        );
        assertThat(fallbackResponse.generationMode()).isEqualTo("FALLBACK");
        assertThat(new GenerateContentRequest(profileId, jobId, "RESUME", ownerId).ownerId()).isEqualTo(ownerId);
    }

    @Test
    void serviceClientConfigCreatesClients() {
        ServiceClientConfig config = new ServiceClientConfig();
        ServiceWebClientFactory factory = new ServiceWebClientFactory(new InternalClientHeaders("key"));

        assertThat(config.profileWebClient("http://localhost:8081", factory)).isNotNull();
        assertThat(config.jobWebClient("http://localhost:8082", factory)).isNotNull();
    }
}
