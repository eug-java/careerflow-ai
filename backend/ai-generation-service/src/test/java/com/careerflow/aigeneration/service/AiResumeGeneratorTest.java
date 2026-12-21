package com.careerflow.aigeneration.service;

import com.careerflow.aigeneration.client.JobResponse;
import com.careerflow.aigeneration.client.ProfileResponse;
import com.careerflow.aigeneration.dto.DocumentType;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.chat.client.ChatClient;

import static org.mockito.Mockito.mock;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

class AiResumeGeneratorTest {

    @Test
    void generateShouldSendProfileAndJobFactsToTheModel() {
        UserChatClientFactory factory = mock(UserChatClientFactory.class);
        ChatClient chatClient = mock(ChatClient.class);
        ChatClient.ChatClientRequestSpec request = mock(ChatClient.ChatClientRequestSpec.class);
        ChatClient.CallResponseSpec response = mock(ChatClient.CallResponseSpec.class);
        ArgumentCaptor<String> prompt = ArgumentCaptor.forClass(String.class);
        when(factory.forUser(TestData.PROFILE_ID)).thenReturn(chatClient);
        when(chatClient.prompt()).thenReturn(request);
        when(request.system(anyString())).thenReturn(request);
        when(request.user(prompt.capture())).thenReturn(request);
        when(request.call()).thenReturn(response);
        when(response.content()).thenReturn("# Resume");

        String content = new AiResumeGenerator(factory)
                .generate(TestData.PROFILE_ID, TestData.profile(), TestData.job(), DocumentType.RESUME);

        assertThat(content).isEqualTo("# Resume");
        assertThat(prompt.getValue()).contains("Evgenii Buianov");
        assertThat(prompt.getValue()).contains("Java (required)");
        assertThat(prompt.getValue()).contains("Present");
    }

    @Test
    void generateShouldDescribeMissingSkillsAndExperience() {
        UserChatClientFactory factory = mock(UserChatClientFactory.class);
        ChatClient chatClient = mock(ChatClient.class);
        ChatClient.ChatClientRequestSpec request = mock(ChatClient.ChatClientRequestSpec.class);
        ChatClient.CallResponseSpec response = mock(ChatClient.CallResponseSpec.class);
        when(factory.forUser(TestData.PROFILE_ID)).thenReturn(chatClient);
        when(chatClient.prompt()).thenReturn(request);
        when(request.system(anyString())).thenReturn(request);
        when(request.user(anyString())).thenReturn(request);
        when(request.call()).thenReturn(response);
        when(response.content()).thenReturn("letter");
        JobResponse job = new JobResponse(
                TestData.JOB_ID, "Engineer", null, null, null,
                BigDecimal.ONE, BigDecimal.TEN, "USD", false, null, List.of()
        );
        ProfileResponse profile = new ProfileResponse(
                TestData.PROFILE_ID, null, null, null, null, null, null, List.of(),
                List.of(new ProfileResponse.ExperienceResponse(
                        UUID.randomUUID(), "Acme", "Dev", null,
                        LocalDate.of(2020, 1, 1), LocalDate.of(2021, 1, 1), false, null
                ))
        );

        String content = new AiResumeGenerator(factory)
                .generate(TestData.PROFILE_ID, profile, job, DocumentType.COVER_LETTER);

        assertThat(content).isEqualTo("letter");

        String missingCollections = new AiResumeGenerator(factory).generate(
                TestData.PROFILE_ID,
                TestData.profileWithoutSkillsAndExperience(),
                TestData.job(),
                DocumentType.RESUME
        );
        assertThat(missingCollections).isEqualTo("letter");

        ProfileResponse emptyExperience = new ProfileResponse(
                TestData.PROFILE_ID, "Jane", "Dev", "jane@example.com", null, "Austin", "Summary",
                List.of(), List.of()
        );
        JobResponse skillsMissing = new JobResponse(
                TestData.JOB_ID, "Engineer", "CareerFlow", "Austin", "FULL_TIME",
                BigDecimal.ONE, BigDecimal.TEN, "USD", true, "Role", null
        );
        assertThat(new AiResumeGenerator(factory).generate(
                TestData.PROFILE_ID, emptyExperience, skillsMissing, DocumentType.RESUME
        )).isEqualTo("letter");
    }
}
