package com.careerflow.aigeneration.service;

import com.careerflow.aigeneration.client.JobClient;
import com.careerflow.aigeneration.client.ProfileClient;
import com.careerflow.aigeneration.dto.DocumentType;
import com.careerflow.aigeneration.dto.GenerateContentResponse;
import com.careerflow.aigeneration.dto.GenerateDocumentRequest;
import com.careerflow.aigeneration.dto.GenerateDocumentResponse;
import com.careerflow.common.event.DocumentGeneratedEvent;
import com.careerflow.common.test.TestAuthSupport;
import com.careerflow.aigeneration.event.DocumentGeneratedEventPublisher;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpHeaders;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AiGenerationServiceTest {

    private ProfileClient profileClient;
    private JobClient jobClient;
    private DraftContentGenerator fallbackGenerator;
    private AiResumeGenerator aiResumeGenerator;
    private DocumentGeneratedEventPublisher eventPublisher;
    private SimpleMeterRegistry meterRegistry;
    private AiGenerationService service;
    private AiMetricsService aiMetricsService;

    @BeforeEach
    void setUp() {
        profileClient = mock(ProfileClient.class);
        jobClient = mock(JobClient.class);
        fallbackGenerator = mock(DraftContentGenerator.class);
        aiResumeGenerator = mock(AiResumeGenerator.class);
        eventPublisher = mock(DocumentGeneratedEventPublisher.class);
        meterRegistry = new SimpleMeterRegistry();
        aiMetricsService = mock(AiMetricsService.class);
        UserChatClientFactory chatClientFactory = mock(UserChatClientFactory.class);

        service = new AiGenerationService(
                profileClient,
                jobClient,
                fallbackGenerator,
                aiResumeGenerator,
                chatClientFactory,
                eventPublisher,
                meterRegistry,
                aiMetricsService
        );
        when(chatClientFactory.resolveModel(any())).thenReturn("gpt-4o-mini");
        TestAuthSupport.authenticateTestUser();
    }

    @AfterEach
    void tearDown() {
        TestAuthSupport.clear();
    }

    @Test
    void generateShouldUseAiContentAndPublishEvent() {
        GenerateDocumentRequest request = new GenerateDocumentRequest(
                TestData.PROFILE_ID,
                TestData.JOB_ID,
                DocumentType.RESUME,
                null
        );
        var profile = TestData.profile();
        var job = TestData.job();
        when(profileClient.getProfile(TestData.PROFILE_ID)).thenReturn(profile);
        when(jobClient.getJob(TestData.JOB_ID)).thenReturn(job);
        when(aiResumeGenerator.generate(any(), eq(profile), eq(job), eq(DocumentType.RESUME)))
                .thenReturn("AI resume content");

        GenerateDocumentResponse response = service.generate(request);

        assertThat(response.profileId()).isEqualTo(TestData.PROFILE_ID);
        assertThat(response.jobId()).isEqualTo(TestData.JOB_ID);
        assertThat(response.documentType()).isEqualTo(DocumentType.RESUME);
        assertThat(response.generationMode()).isEqualTo("AI");
        assertThat(response.model()).isEqualTo("gpt-4o-mini");
        assertThat(response.content()).isEqualTo("AI resume content");
        assertThat(response.generatedAt()).isNotNull();
        assertThat(response.savedDocument()).isNull();

        ArgumentCaptor<DocumentGeneratedEvent> eventCaptor = ArgumentCaptor.forClass(DocumentGeneratedEvent.class);
        verify(eventPublisher).publish(eventCaptor.capture());
        DocumentGeneratedEvent event = eventCaptor.getValue();
        assertThat(event.eventId()).isNotNull();
        assertThat(event.profileId()).isEqualTo(TestData.PROFILE_ID);
        assertThat(event.jobId()).isEqualTo(TestData.JOB_ID);
        assertThat(event.documentType()).isEqualTo("RESUME");
        assertThat(event.content()).isEqualTo("AI resume content");
        assertThat(event.generatedAt()).isNotNull();

        assertThat(meterRegistry.counter("careerflow_ai_generations_total").count()).isEqualTo(1.0);
        verifyNoInteractions(fallbackGenerator);
    }

    @Test
    void generateShouldFallbackWhenAiGenerationFails() {
        GenerateDocumentRequest request = new GenerateDocumentRequest(
                TestData.PROFILE_ID,
                TestData.JOB_ID,
                DocumentType.COVER_LETTER,
                null
        );
        var profile = TestData.profile();
        var job = TestData.job();
        when(profileClient.getProfile(TestData.PROFILE_ID)).thenReturn(profile);
        when(jobClient.getJob(TestData.JOB_ID)).thenReturn(job);
        when(aiResumeGenerator.generate(any(), any(), any(), eq(DocumentType.COVER_LETTER)))
                .thenThrow(new RuntimeException("OpenAI is unavailable"));
        when(fallbackGenerator.generate(profile, job, DocumentType.COVER_LETTER))
                .thenReturn("Fallback cover letter");

        GenerateDocumentResponse response = service.generate(request);

        assertThat(response.generationMode()).isEqualTo("FALLBACK");
        assertThat(response.model()).isEqualTo("deterministic-template");
        assertThat(response.content()).isEqualTo("Fallback cover letter");
        assertThat(meterRegistry.counter("careerflow_ai_generations_total").count()).isEqualTo(0.0);
        verify(eventPublisher).publish(any(DocumentGeneratedEvent.class));
    }

    @Test
    void generateShouldThrowIllegalArgumentExceptionWhenProfileNotFound() {
        GenerateDocumentRequest request = new GenerateDocumentRequest(
                TestData.PROFILE_ID,
                TestData.JOB_ID,
                DocumentType.RESUME,
                null
        );
        WebClientResponseException notFound = WebClientResponseException.create(
                404,
                "Not Found",
                HttpHeaders.EMPTY,
                new byte[0],
                StandardCharsets.UTF_8
        );
        when(profileClient.getProfile(TestData.PROFILE_ID)).thenThrow(notFound);

        assertThatThrownBy(() -> service.generate(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Profile not found")
                .hasMessageContaining(TestData.PROFILE_ID.toString());

        verifyNoInteractions(jobClient, aiResumeGenerator, fallbackGenerator, eventPublisher);
    }

    @Test
    void generateContentOnlyShouldNotPublishEvent() {
        GenerateDocumentRequest request = new GenerateDocumentRequest(
                TestData.PROFILE_ID,
                TestData.JOB_ID,
                DocumentType.RESUME,
                null
        );
        var profile = TestData.profile();
        var job = TestData.job();
        when(profileClient.getProfile(TestData.PROFILE_ID)).thenReturn(profile);
        when(jobClient.getJob(TestData.JOB_ID)).thenReturn(job);
        when(aiResumeGenerator.generate(any(), eq(profile), eq(job), eq(DocumentType.RESUME)))
                .thenReturn("AI content only");

        GenerateContentResponse response = service.generateContentOnly(request);

        assertThat(response.profileId()).isEqualTo(TestData.PROFILE_ID);
        assertThat(response.jobId()).isEqualTo(TestData.JOB_ID);
        assertThat(response.documentType()).isEqualTo(DocumentType.RESUME);
        assertThat(response.generationMode()).isEqualTo("AI");
        assertThat(response.model()).isEqualTo("gpt-4o-mini");
        assertThat(response.content()).isEqualTo("AI content only");
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void generateShouldIgnoreSpoofedOwnerIdForUserRequests() {
        UUID spoofedOwnerId = UUID.fromString("11111111-2222-3333-4444-555555555555");
        UUID authenticatedUserId = TestAuthSupport.authenticateTestUser();
        GenerateDocumentRequest request = new GenerateDocumentRequest(
                TestData.PROFILE_ID,
                TestData.JOB_ID,
                DocumentType.RESUME,
                spoofedOwnerId
        );
        var profile = TestData.profile();
        var job = TestData.job();
        when(profileClient.getProfile(TestData.PROFILE_ID)).thenReturn(profile);
        when(jobClient.getJob(TestData.JOB_ID)).thenReturn(job);
        when(aiResumeGenerator.generate(eq(authenticatedUserId), eq(profile), eq(job), eq(DocumentType.RESUME)))
                .thenReturn("AI resume content");

        service.generate(request);

        verify(aiResumeGenerator).generate(eq(authenticatedUserId), eq(profile), eq(job), eq(DocumentType.RESUME));
        verify(aiResumeGenerator, never()).generate(eq(spoofedOwnerId), any(), any(), any());
    }

    @Test
    void generateContentOnlyFallsBackAndInternalCallsUseOwnerId() {
        UUID ownerId = UUID.randomUUID();
        org.springframework.security.core.context.SecurityContextHolder.getContext().setAuthentication(
                new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                        "internal",
                        null,
                        java.util.List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_INTERNAL"))
                )
        );
        GenerateDocumentRequest request = new GenerateDocumentRequest(
                TestData.PROFILE_ID, TestData.JOB_ID, DocumentType.RESUME, ownerId
        );
        var profile = TestData.profile();
        var job = TestData.job();
        when(profileClient.getProfile(TestData.PROFILE_ID)).thenReturn(profile);
        when(jobClient.getJob(TestData.JOB_ID)).thenReturn(job);
        when(aiResumeGenerator.generate(eq(ownerId), eq(profile), eq(job), eq(DocumentType.RESUME)))
                .thenThrow(new RuntimeException("down"));
        when(fallbackGenerator.generate(profile, job, DocumentType.RESUME)).thenReturn("fallback");

        GenerateContentResponse response = service.generateContentOnly(request);

        assertThat(response.generationMode()).isEqualTo("FALLBACK");
        assertThat(response.content()).isEqualTo("fallback");
    }

    @Test
    void internalCallWithoutOwnerIdUsesAuthenticatedUser() {
        UUID authenticatedUserId = UUID.randomUUID();
        org.springframework.security.core.context.SecurityContextHolder.getContext().setAuthentication(
                new org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken(
                        org.springframework.security.oauth2.jwt.Jwt.withTokenValue("token")
                                .header("alg", "none")
                                .subject("demo")
                                .claim("userId", authenticatedUserId.toString())
                                .build(),
                        java.util.List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_INTERNAL"))
                )
        );
        GenerateDocumentRequest request = new GenerateDocumentRequest(
                TestData.PROFILE_ID, TestData.JOB_ID, DocumentType.RESUME, null
        );
        var profile = TestData.profile();
        var job = TestData.job();
        when(profileClient.getProfile(TestData.PROFILE_ID)).thenReturn(profile);
        when(jobClient.getJob(TestData.JOB_ID)).thenReturn(job);
        when(aiResumeGenerator.generate(eq(authenticatedUserId), eq(profile), eq(job), eq(DocumentType.RESUME)))
                .thenReturn("AI content");

        GenerateContentResponse response = service.generateContentOnly(request);

        assertThat(response.content()).isEqualTo("AI content");
        verify(aiResumeGenerator).generate(eq(authenticatedUserId), eq(profile), eq(job), eq(DocumentType.RESUME));
    }
}
