package com.careerflow.document.service;

import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mockConstruction;

class DocxExportServiceTest {

    private final DocxExportService service = new DocxExportService();

    @Test
    void toDocxShouldCreateReadableDocxAndCleanMarkdownSyntax() throws Exception {
        String markdown = """
                ```markdown
                # John Doe
                ## Experience
                - **Java** developer
                Regular `text`
                ```
                """;

        byte[] bytes = service.toDocx(markdown);

        assertThat(bytes).isNotEmpty();
        try (XWPFDocument document = new XWPFDocument(new ByteArrayInputStream(bytes))) {
            String text = document.getParagraphs()
                    .stream()
                    .map(paragraph -> paragraph.getText())
                    .reduce("", (left, right) -> left + "\n" + right);

            assertThat(text).contains("John Doe");
            assertThat(text).contains("Experience");
            assertThat(text).contains("• Java developer");
            assertThat(text).contains("Regular text");
            assertThat(text).doesNotContain("**");
            assertThat(text).doesNotContain("`");
        }
    }

    @Test
    void toDocxShouldTreatNullAsEmptyDocument() {
        byte[] bytes = service.toDocx(null);

        assertThat(bytes).isNotEmpty();
    }

    @Test
    void toDocxShouldRenderHeadingsBulletsAndBlankLines() throws Exception {
        byte[] bytes = service.toDocx("""
                ```
                # Title

                ### Detail
                Plain paragraph
                ```
                """);

        try (XWPFDocument document = new XWPFDocument(new ByteArrayInputStream(bytes))) {
            String text = document.getParagraphs().stream()
                    .map(paragraph -> paragraph.getText())
                    .reduce("", (left, right) -> left + "\n" + right);
            assertThat(text).contains("Title");
            assertThat(text).contains("Detail");
            assertThat(text).contains("Plain paragraph");
        }
    }

    @Test
    void toDocxShouldWrapWriteFailures() {
        try (var ignored = mockConstruction(XWPFDocument.class, (document, context) ->
                doThrow(new IOException("docx down")).when(document).write(any()))) {
            assertThatThrownBy(() -> service.toDocx("Resume"))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Failed to export document to DOCX");
        }
    }

    @Test
    void addLineTreatsNullAsBlankParagraph() throws Exception {
        var method = DocxExportService.class.getDeclaredMethod("addLine", XWPFDocument.class, String.class);
        method.setAccessible(true);
        try (XWPFDocument document = new XWPFDocument()) {
            method.invoke(service, document, null);
            assertThat(document.getParagraphs()).hasSize(1);
        }
    }
}
