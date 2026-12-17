package com.example.movieapi.configuration;

import com.example.movieapi.service.EncryptedOAuth2AuthorizedClientService;
import com.example.movieapi.service.TokenEncryptionService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.security.oauth2.client.*;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.web.client.RestClient;

@Configuration
public class OAuth2ClientConfig {

    @Bean
    public OAuth2AuthorizedClientService authorizedClientService(JdbcOperations jdbcOperations, ClientRegistrationRepository clientRegistrationRepository, TokenEncryptionService encryptionService) {
        OAuth2AuthorizedClientService jdbcService = new JdbcOAuth2AuthorizedClientService(jdbcOperations, clientRegistrationRepository);
        return new EncryptedOAuth2AuthorizedClientService(jdbcService, encryptionService);
    }

    @Bean
    public OAuth2AuthorizedClientManager authorizedClientManager(ClientRegistrationRepository clientRegistrationRepository, OAuth2AuthorizedClientService authorizedClientService) {
        var manager = new AuthorizedClientServiceOAuth2AuthorizedClientManager(clientRegistrationRepository, authorizedClientService);

        manager.setAuthorizedClientProvider(
                OAuth2AuthorizedClientProviderBuilder.builder()
                .refreshToken()
                .build());

        return manager;
    }

    @Bean
    public RestClient googleOAuthRestClient() {
        return RestClient.builder()
                .baseUrl("https://oauth2.googleapis.com")
                .build();
    }
}
