package com.careerflow.document.entity;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class DocumentEntityTest {

    @Test
    void generatedDocumentLifecycleAndAccessors() throws Exception {
        GeneratedDocument document = new GeneratedDocument();
        document.setProfileId(UUID.randomUUID());
        document.setOwnerId(UUID.randomUUID());
        document.setSourceEventId(UUID.randomUUID());
        document.setJobId(UUID.randomUUID());
        document.setDocumentType("RESUME");
        document.setFileName("resume.md");
        document.setContentType("text/markdown");
        document.setStorageBucket("documents");
        document.setStorageKey("key");
        var persist = GeneratedDocument.class.getDeclaredMethod("prePersist");
        persist.setAccessible(true);
        persist.invoke(document);

        assertThat(document.getId()).isNotNull();
        assertThat(document.getProfileId()).isNotNull();
        assertThat(document.getOwnerId()).isNotNull();
        assertThat(document.getSourceEventId()).isNotNull();
        assertThat(document.getJobId()).isNotNull();
        assertThat(document.getDocumentType()).isEqualTo("RESUME");
        assertThat(document.getFileName()).isEqualTo("resume.md");
        assertThat(document.getContentType()).isEqualTo("text/markdown");
        assertThat(document.getStorageBucket()).isEqualTo("documents");
        assertThat(document.getStorageKey()).isEqualTo("key");
        assertThat(document.getCreatedAt()).isNotNull();
    }

    @Test
    void processedEventStoresEventId() {
        UUID eventId = UUID.randomUUID();
        assertThat(new ProcessedEvent(eventId).getEventId()).isEqualTo(eventId);
    }
}
