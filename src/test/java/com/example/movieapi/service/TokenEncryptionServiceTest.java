package com.example.movieapi.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.encrypt.AesBytesEncryptor;
import org.springframework.security.crypto.encrypt.BytesEncryptor;
import org.springframework.security.crypto.keygen.KeyGenerators;

import static org.assertj.core.api.Assertions.*;

class TokenEncryptionServiceTest {

    private TokenEncryptionService tokenEncryptionService;

    @BeforeEach
    void setUp() {
        BytesEncryptor encryptor = new AesBytesEncryptor(
                "test-password",
                "0123456789abcdef",
                KeyGenerators.secureRandom(16),
                AesBytesEncryptor.CipherAlgorithm.GCM
        );

        tokenEncryptionService = new TokenEncryptionService(encryptor);
    }

    @Test
    void shouldEncryptAndDecryptToken() {
        String original = "secret-google-token";

        String encrypted = tokenEncryptionService.encrypt(original);

        assertThat(original).isNotEqualTo(encrypted);
        assertThat(encrypted).isBase64();

        String decrypted = tokenEncryptionService.decrypt(encrypted);

        assertThat(decrypted).isEqualTo(original);
    }

    @Test
    void shouldProduceDifferentCiphertextForSameInput() {
        String original = "secret-google-token";

        String encrypted1 = tokenEncryptionService.encrypt(original);
        String encrypted2 = tokenEncryptionService.encrypt(original);

        assertThat(encrypted1).isNotEqualTo(encrypted2);

        assertThat(original)
                .isEqualTo(tokenEncryptionService.decrypt(encrypted1))
                .isEqualTo(tokenEncryptionService.decrypt(encrypted2));
    }

    @Test
    void shouldReturnNullForNullToken() {

        assertThat(tokenEncryptionService.encrypt(null)).isNull();
        assertThat(tokenEncryptionService.decrypt(null)).isNull();
    }

    @Test
    void shouldFailWhenCiphertextIsModified() {
        String original = "secret-google-token";

        String encrypted = tokenEncryptionService.encrypt(original);

        char temperedChar = encrypted.charAt(0) == 'A' ? 'B' : 'A';

        String tempered = temperedChar + encrypted.substring(1);

        assertThatThrownBy(() ->tokenEncryptionService.decrypt(tempered))
                .isInstanceOf(IllegalStateException.class);
    }
}