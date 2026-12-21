package com.careerflow.document.config;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MinioConfigTest {

    @Test
    void minioClientBuildsWithAndWithoutRegion() {
        MinioConfig config = new MinioConfig();

        assertThat(config.minioClient("http://localhost:9000", "access", "secret", "")).isNotNull();
        assertThat(config.minioClient("http://localhost:9000", "access", "secret", "us-east-1")).isNotNull();
        assertThat(config.minioClient("http://localhost:9000", "access", "secret", null)).isNotNull();
    }
}
