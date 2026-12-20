package com.careerflow.aigeneration.service;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ResumeTextExtractorTest {

    private final ResumeTextExtractor extractor = new ResumeTextExtractor();

    @Test
    void extractTextReturnsTrimmedPlainText() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "resume.txt", "text/plain", "  Jane Doe resume  ".getBytes(StandardCharsets.UTF_8)
        );

        assertThat(extractor.extractText(file)).isEqualTo("Jane Doe resume");
    }

    @Test
    void extractTextRejectsBlankContent() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "empty.txt", "text/plain", "   ".getBytes(StandardCharsets.UTF_8)
        );

        assertThatThrownBy(() -> extractor.extractText(file))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Could not extract text");
    }

    @Test
    void extractTextWrapsReadFailures() throws Exception {
        org.springframework.web.multipart.MultipartFile file = org.mockito.Mockito.mock(
                org.springframework.web.multipart.MultipartFile.class
        );
        org.mockito.Mockito.when(file.getInputStream()).thenThrow(new java.io.IOException("disk"));

        assertThatThrownBy(() -> extractor.extractText(file))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Failed to read uploaded resume");
    }
}
