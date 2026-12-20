package com.careerflow.aigeneration.controller;

import com.careerflow.aigeneration.dto.DocumentType;
import com.careerflow.aigeneration.dto.GenerateContentResponse;
import com.careerflow.aigeneration.dto.GenerateDocumentRequest;
import com.careerflow.aigeneration.dto.GenerateDocumentResponse;
import com.careerflow.aigeneration.dto.ParsedJobDescriptionResponse;
import com.careerflow.aigeneration.dto.ParsedJobSkillResponse;
import com.careerflow.aigeneration.service.AiGenerationService;
import com.careerflow.aigeneration.service.JobDescriptionParserService;
import com.careerflow.aigeneration.service.ResumeParserService;
import com.careerflow.aigeneration.service.ResumeTextExtractor;
import com.careerflow.common.test.TestAuthSupport;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AiGenerationControllerTest {

    private static final UUID PROFILE_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID JOB_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");

    private final AiGenerationService service = mock(AiGenerationService.class);
    private final JobDescriptionParserService parserService = mock(JobDescriptionParserService.class);
    private final ResumeParserService resumeParserService = mock(ResumeParserService.class);
    private final ResumeTextExtractor resumeTextExtractor = mock(ResumeTextExtractor.class);
    private final AiGenerationController controller = new AiGenerationController(
            service, parserService, resumeParserService, resumeTextExtractor
    );

    @BeforeEach
    void setUp() {
        TestAuthSupport.authenticateTestUser();
    }

    @AfterEach
    void tearDown() {
        TestAuthSupport.clear();
    }

    @Test
    void generateShouldDelegateToService() {
        GenerateDocumentRequest request = new GenerateDocumentRequest(PROFILE_ID, JOB_ID, DocumentType.RESUME, null);
        GenerateDocumentResponse expected = new GenerateDocumentResponse(
                PROFILE_ID,
                JOB_ID,
                DocumentType.RESUME,
                "AI",
                "gpt-4o-mini",
                "content",
                null,
                Instant.parse("2026-05-23T10:00:00Z")
        );
        when(service.generate(request)).thenReturn(expected);

        GenerateDocumentResponse actual = controller.generate(request);

        assertThat(actual).isEqualTo(expected);
        verify(service).generate(request);
    }

    @Test
    void generateContentShouldDelegateToService() {
        GenerateDocumentRequest request = new GenerateDocumentRequest(PROFILE_ID, JOB_ID, DocumentType.COVER_LETTER, null);
        GenerateContentResponse expected = new GenerateContentResponse(
                PROFILE_ID,
                JOB_ID,
                DocumentType.COVER_LETTER,
                "FALLBACK",
                "deterministic-template",
                "content"
        );
        when(service.generateContentOnly(request)).thenReturn(expected);

        GenerateContentResponse actual = controller.generateContent(request);

        assertThat(actual).isEqualTo(expected);
        verify(service).generateContentOnly(request);
    }

    @Test
    void parseJobDescriptionShouldDelegateToParserService() {
        ParsedJobDescriptionResponse expected = new ParsedJobDescriptionResponse(
                "Senior Java Engineer",
                "CareerFlow",
                "Austin, TX",
                "Full-time",
                120000.0,
                150000.0,
                "USD",
                true,
                "Build backend services.",
                List.of(new ParsedJobSkillResponse("Java", true))
        );
        when(parserService.parse(any(), eq("raw job description"))).thenReturn(expected);

        ParsedJobDescriptionResponse actual = controller.parseJobDescription(
                new com.careerflow.aigeneration.dto.ParseJobDescriptionRequest("raw job description")
        );

        assertThat(actual).isEqualTo(expected);
        verify(parserService).parse(any(), eq("raw job description"));
    }

    @Test
    void parseResumeShouldDelegateToResumeParser() {
        var expected = new com.careerflow.aigeneration.dto.ParsedResumeResponse(
                "Jane", "Engineer", "jane@example.com", null, "Austin", "CITY", "Summary", List.of(), List.of()
        );
        when(resumeParserService.parse(any(), eq("resume text"))).thenReturn(expected);

        var actual = controller.parseResume(new com.careerflow.aigeneration.dto.ParseResumeRequest("resume text"));

        assertThat(actual).isEqualTo(expected);
    }

    @Test
    void parseResumeFileShouldExtractTextThenParse() {
        var file = mock(org.springframework.web.multipart.MultipartFile.class);
        var expected = new com.careerflow.aigeneration.dto.ParsedResumeResponse(
                "Jane", "Engineer", "jane@example.com", null, "Austin", "CITY", "Summary", List.of(), List.of()
        );
        when(resumeTextExtractor.extractText(file)).thenReturn("extracted");
        when(resumeParserService.parse(any(), eq("extracted"))).thenReturn(expected);

        assertThat(controller.parseResumeFile(file)).isEqualTo(expected);
    }
}
