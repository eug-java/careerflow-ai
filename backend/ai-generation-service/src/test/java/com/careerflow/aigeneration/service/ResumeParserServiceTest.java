package com.careerflow.aigeneration.service;

import com.careerflow.aigeneration.dto.ParsedResumeResponse;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import tools.jackson.databind.json.JsonMapper;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ResumeParserServiceTest {

    private static final UUID USER_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");

    @Test
    void parseShouldReturnStructuredResume() {
        UserChatClientFactory factory = mock(UserChatClientFactory.class);
        ChatClient chatClient = mock(ChatClient.class, RETURNS_DEEP_STUBS);
        when(factory.forUser(USER_ID)).thenReturn(chatClient);
        when(chatClient.prompt().system(anyString()).user(anyString()).call().content()).thenReturn("""
                {
                  "fullName": "Jane Doe",
                  "professionalTitle": "Engineer",
                  "email": "jane@example.com",
                  "phone": null,
                  "location": "Austin, TX",
                  "locationPreference": "CITY",
                  "summary": "Backend engineer",
                  "skills": [{"name":"Java","category":"Backend","yearsOfExperience":6}],
                  "experiences": [{"companyName":"Acme","positionTitle":"Engineer","location":"Austin","startDate":"2020-01-01","endDate":null,"currentPosition":true,"description":"APIs"}]
                }
                """);

        ParsedResumeResponse response = new ResumeParserService(factory, JsonMapper.builder().build())
                .parse(USER_ID, "resume");

        assertThat(response.fullName()).isEqualTo("Jane Doe");
        assertThat(response.locationPreference()).isEqualTo("CITY");
        assertThat(response.skills().getFirst().name()).isEqualTo("Java");
        assertThat(response.experiences().getFirst().companyName()).isEqualTo("Acme");
    }

    @Test
    void parseShouldWrapInvalidModelOutput() {
        UserChatClientFactory factory = mock(UserChatClientFactory.class);
        ChatClient chatClient = mock(ChatClient.class, RETURNS_DEEP_STUBS);
        when(factory.forUser(USER_ID)).thenReturn(chatClient);
        when(chatClient.prompt().system(anyString()).user(anyString()).call().content()).thenReturn("nope");

        assertThatThrownBy(() -> new ResumeParserService(factory, JsonMapper.builder().build()).parse(USER_ID, "resume"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Failed to parse resume with AI");
    }
}
