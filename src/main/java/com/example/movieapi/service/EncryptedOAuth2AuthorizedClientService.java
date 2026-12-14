package com.example.movieapi.service;

import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.OAuth2RefreshToken;


public class EncryptedOAuth2AuthorizedClientService implements OAuth2AuthorizedClientService {

    private final OAuth2AuthorizedClientService delegate;
    private final TokenEncryptionService encryptionService;

    public EncryptedOAuth2AuthorizedClientService(OAuth2AuthorizedClientService delegate, TokenEncryptionService encryptionService) {
        this.delegate = delegate;
        this.encryptionService = encryptionService;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends OAuth2AuthorizedClient> T loadAuthorizedClient(String clientRegistrationId, String principalName) {
        OAuth2AuthorizedClient encryptedClient = delegate.loadAuthorizedClient(clientRegistrationId, principalName);
        if (encryptedClient == null) {
            return null;
        }

        OAuth2AccessToken encryptedAccessToken = encryptedClient.getAccessToken();
        OAuth2RefreshToken encryptedRefreshToken = encryptedClient.getRefreshToken();

        OAuth2AccessToken decryptedAccessToken = new OAuth2AccessToken(encryptedAccessToken.getTokenType(), encryptionService.decrypt(encryptedAccessToken.getTokenValue()), encryptedAccessToken.getIssuedAt(), encryptedAccessToken.getExpiresAt(), encryptedAccessToken.getScopes());

        OAuth2RefreshToken decryptedRefreshToken = null;
        if (encryptedRefreshToken != null) {
            decryptedRefreshToken = new OAuth2RefreshToken(encryptionService.decrypt(encryptedRefreshToken.getTokenValue()), encryptedRefreshToken.getIssuedAt());
        }

        OAuth2AuthorizedClient decryptedClient =
                new OAuth2AuthorizedClient(
                        encryptedClient.getClientRegistration(),
                        principalName,
                        decryptedAccessToken,
                        decryptedRefreshToken
                );

        return (T) decryptedClient;
    }

    @Override
    public void saveAuthorizedClient(OAuth2AuthorizedClient authorizedClient, Authentication principal) {
        OAuth2AccessToken originalAccessToken = authorizedClient.getAccessToken();

        OAuth2RefreshToken originalRefreshToken = authorizedClient.getRefreshToken();

        OAuth2AccessToken encryptedAccessToken = new OAuth2AccessToken(
                originalAccessToken.getTokenType(),
                encryptionService.encrypt(originalAccessToken.getTokenValue()),
                originalAccessToken.getIssuedAt(),
                originalAccessToken.getExpiresAt(),
                originalAccessToken.getScopes()
        );

        OAuth2RefreshToken encryptedRefreshToken = null;
        if (originalRefreshToken != null) {
            encryptedRefreshToken = new OAuth2RefreshToken(
                    encryptionService.encrypt(originalRefreshToken.getTokenValue()),
                    originalRefreshToken.getIssuedAt()
            );
        }

        OAuth2AuthorizedClient encryptedClient = new OAuth2AuthorizedClient(
                authorizedClient.getClientRegistration(),
                principal.getName(),
                encryptedAccessToken,
                encryptedRefreshToken
        );

        delegate.saveAuthorizedClient(encryptedClient, principal);
    }

    @Override
    public void removeAuthorizedClient(String clientRegistrationId, String principalName) {
        delegate.removeAuthorizedClient(clientRegistrationId, principalName);
    }
}
