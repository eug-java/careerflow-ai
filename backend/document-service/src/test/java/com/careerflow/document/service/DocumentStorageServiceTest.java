package com.careerflow.document.service;

import io.minio.GetObjectResponse;
import io.minio.MinioClient;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DocumentStorageServiceTest {

    @Test
    void uploadCreatesBucketWhenMissingAndStoresMarkdown() throws Exception {
        MinioClient minioClient = mock(MinioClient.class);
        when(minioClient.bucketExists(any())).thenReturn(false);
        DocumentStorageService service = new DocumentStorageService(minioClient, "documents");

        assertThat(service.uploadText("resume.md", "# Resume")).isEqualTo("documents");

        verify(minioClient).makeBucket(any());
        verify(minioClient).putObject(any());
    }

    @Test
    void downloadReadsStoredText() throws Exception {
        MinioClient minioClient = mock(MinioClient.class);
        GetObjectResponse response = mock(GetObjectResponse.class);
        when(response.readAllBytes()).thenReturn("stored".getBytes());
        when(minioClient.getObject(any())).thenReturn(response);

        assertThat(new DocumentStorageService(minioClient, "documents").downloadText("resume.md")).isEqualTo("stored");
    }

    @Test
    void deleteRemovesObject() throws Exception {
        MinioClient minioClient = mock(MinioClient.class);

        new DocumentStorageService(minioClient, "documents").delete("resume.md");

        verify(minioClient).removeObject(any());
    }

    @Test
    void initCreatesMissingBucketAndFailuresAreWrapped() throws Exception {
        MinioClient minioClient = mock(MinioClient.class);
        when(minioClient.bucketExists(any())).thenReturn(false);
        DocumentStorageService service = new DocumentStorageService(minioClient, "documents");
        service.init();
        verify(minioClient).makeBucket(any());

        when(minioClient.bucketExists(any())).thenThrow(new IllegalStateException("down"));
        assertThatThrownBy(service::init).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Failed to initialize MinIO bucket");
        assertThatThrownBy(() -> service.uploadText("k", "v")).hasMessageContaining("Failed to upload");
        when(minioClient.getObject(any())).thenThrow(new IllegalStateException("missing"));
        assertThatThrownBy(() -> service.downloadText("k")).hasMessageContaining("Failed to download");
        doThrow(new IllegalStateException("nope")).when(minioClient).removeObject(any());
        assertThatThrownBy(() -> service.delete("k")).hasMessageContaining("Failed to delete");
    }

    @Test
    void initSkipsExistingBucket() throws Exception {
        MinioClient minioClient = mock(MinioClient.class);
        when(minioClient.bucketExists(any())).thenReturn(true);

        new DocumentStorageService(minioClient, "documents").init();

        verify(minioClient, org.mockito.Mockito.never()).makeBucket(any());
    }
}
