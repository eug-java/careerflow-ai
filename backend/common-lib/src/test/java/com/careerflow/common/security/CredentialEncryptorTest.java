package com.careerflow.common.security;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CredentialEncryptorTest {

    @Test
    void encryptAndDecryptShouldRoundTrip() {
        CredentialEncryptor encryptor = new CredentialEncryptor("0123456789abcdef0123456789abcdef");

        String encrypted = encryptor.encrypt("sk-test-key");
        String decrypted = encryptor.decrypt(encrypted);

        assertThat(decrypted).isEqualTo("sk-test-key");
        assertThat(encrypted).isNotEqualTo("sk-test-key");
    }

    @Test
    void encryptShouldAcceptShortAndLongKeys() {
        CredentialEncryptor shortKey = new CredentialEncryptor("short");
        CredentialEncryptor longKey = new CredentialEncryptor("0123456789abcdef0123456789abcdef-extra");

        assertThat(shortKey.decrypt(shortKey.encrypt("secret"))).isEqualTo("secret");
        assertThat(longKey.decrypt(longKey.encrypt("secret"))).isEqualTo("secret");
    }

    @Test
    void decryptShouldRejectTamperedPayload() {
        CredentialEncryptor encryptor = new CredentialEncryptor("0123456789abcdef0123456789abcdef");

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> encryptor.decrypt("not-valid"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Failed to decrypt credential");
    }

    @Test
    void encryptShouldRejectNullPlaintext() {
        CredentialEncryptor encryptor = new CredentialEncryptor("0123456789abcdef0123456789abcdef");

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> encryptor.encrypt(null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Failed to encrypt credential");
    }
}
