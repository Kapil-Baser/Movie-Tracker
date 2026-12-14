package com.example.movieapi.configuration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.encrypt.AesBytesEncryptor;
import org.springframework.security.crypto.encrypt.AesBytesEncryptor.CipherAlgorithm;
import org.springframework.security.crypto.encrypt.BytesEncryptor;
import org.springframework.security.crypto.keygen.KeyGenerators;

@Configuration
public class TokenEncryptorConfig {

    @Value("${security.oauth2.token-encryption-password}")
    private String password;
    @Value("${security.oauth2.token-encryption-salt}")
    private String salt;

    @Bean
    public BytesEncryptor tokenEncryptor() {
        return new AesBytesEncryptor(
                password,
                salt,
                KeyGenerators.secureRandom(16),
                CipherAlgorithm.GCM
        );
    }
}
