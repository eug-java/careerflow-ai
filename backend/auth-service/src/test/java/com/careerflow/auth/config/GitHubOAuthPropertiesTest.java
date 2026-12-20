package com.careerflow.auth.config;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class GitHubOAuthPropertiesTest {

    @Test
    void isConfiguredRequiresEveryCredential() {
        assertThat(new GitHubOAuthProperties("id", "secret", "http://localhost/callback").isConfigured()).isTrue();
        assertThat(new GitHubOAuthProperties(" ", "secret", "http://localhost/callback").isConfigured()).isFalse();
        assertThat(new GitHubOAuthProperties("id", "", "http://localhost/callback").isConfigured()).isFalse();
        assertThat(new GitHubOAuthProperties("id", "secret", null).isConfigured()).isFalse();
        assertThat(new GitHubOAuthProperties(null, "secret", "http://localhost/callback").isConfigured()).isFalse();
        assertThat(new GitHubOAuthProperties("id", null, "http://localhost/callback").isConfigured()).isFalse();
        assertThat(new GitHubOAuthProperties("id", "secret", " ").isConfigured()).isFalse();
    }
}
