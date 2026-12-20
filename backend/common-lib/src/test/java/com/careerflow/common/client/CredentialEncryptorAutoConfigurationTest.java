package com.careerflow.common.client;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CredentialEncryptorAutoConfigurationTest {

    @Test
    void nestedConfigurationCanBeConstructed() {
        assertThat(new CareerflowClientAutoConfiguration.CredentialEncryptorAutoConfiguration()).isNotNull();
    }
}
