package com.careerflow.document.service;

import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mockConstruction;

class PdfExportServiceTest {

    private final PdfExportService service = new PdfExportService();

    @Test
    void toPdfShouldCreatePdfBytesFromMarkdown() {
        byte[] bytes = service.toPdf("""
                ```markdown
                # John Doe
                - Java developer
                ```
                """);

        assertThat(bytes).isNotEmpty();
        assertThat(new String(bytes, 0, Math.min(bytes.length, 5))).startsWith("%PDF");
    }

    @Test
    void toPdfShouldTreatNullAsEmptyDocument() {
        byte[] bytes = service.toPdf(null);

        assertThat(bytes).isNotEmpty();
        assertThat(new String(bytes, 0, Math.min(bytes.length, 5))).startsWith("%PDF");
    }

    @Test
    void toPdfShouldStripPlainCodeFence() {
        byte[] bytes = service.toPdf("""
                ```
                Resume body
                ```
                """);

        assertThat(new String(bytes, 0, Math.min(bytes.length, 5))).startsWith("%PDF");
    }

    @Test
    void toPdfShouldWrapRendererFailures() {
        try (var ignored = mockConstruction(PdfRendererBuilder.class, (builder, context) ->
                doThrow(new IOException("renderer down")).when(builder).run())) {
            assertThatThrownBy(() -> service.toPdf("Resume"))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Failed to export document to PDF");
        }
    }
}
