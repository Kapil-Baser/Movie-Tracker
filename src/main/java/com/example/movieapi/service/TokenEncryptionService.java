package com.example.movieapi.service;

import org.springframework.security.crypto.encrypt.BytesEncryptor;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

@Service
public class TokenEncryptionService {

    private final BytesEncryptor encryptor;

    public TokenEncryptionService(BytesEncryptor encryptor) {
        this.encryptor = encryptor;
    }

    public String encrypt(String plainText) {
        if (plainText == null || plainText.isEmpty()) {
            return null;
        }

        byte[] encrypted = encryptor.encrypt(plainText.getBytes(StandardCharsets.UTF_8));

        return Base64.getEncoder().encodeToString(encrypted);
    }

    public String decrypt(String encryptedValue) {
        if (encryptedValue == null) {
            return null;
        }

        byte[] encrypted = Base64.getDecoder().decode(encryptedValue);

        byte[] decrypted = encryptor.decrypt(encrypted);

        return new String(decrypted, StandardCharsets.UTF_8);
    }
}
