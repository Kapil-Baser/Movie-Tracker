package com.example.movieapi.integration;

import jakarta.transaction.Transactional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.OAuth2RefreshToken;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Map;

import static org.assertj.core.api.Assertions.*;

@Transactional
@Testcontainers
@SpringBootTest(properties = "spring.quartz.auto-startup=false")
class EncryptedOAuth2AuthorizedClientServiceTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18-alpine");

    @Autowired
    JdbcTemplate jdbcTemplate;

    @Autowired
    OAuth2AuthorizedClientService encryptedClientService;

    @Autowired
    ClientRegistrationRepository clientRegistrationRepository;

    Authentication createGoogleAuthentication() {
        // 1. Create a mock Google ID token with the standard claims your DB entity expects
        OidcIdToken idToken = new OidcIdToken(
                "mock-id-token-value",
                Instant.now(),
                Instant.now().plusSeconds(3600),
                Map.of(
                        "sub", "109876543210987654321", // Google's unique user ID
                        "email", "alice@gmail.com",
                        "name", "Alice Smith"
                )
        );

// 2. Wrap it in a DefaultOidcUser (implements both OidcUser and OAuth2User)
        var authorities = AuthorityUtils.createAuthorityList("ROLE_USER");
        OidcUser googleUser = new DefaultOidcUser(authorities, idToken, "sub");

// 3. Build the OAuth2AuthenticationToken for the "google" registration
        return new OAuth2AuthenticationToken(
                googleUser,
                authorities,
                "google"
        );
    }

    @Test
    void shouldSaveAuthorizedClientWithEncryptedTokens() {
        ClientRegistration clientRegistration = clientRegistrationRepository.findByRegistrationId("google");
        Authentication googleAuth = createGoogleAuthentication();
        String accessToken = "secret-access-token";
        Instant issuedAt = Instant.now();
        Instant expireAt = issuedAt.plusSeconds(600);
        OAuth2AccessToken oAuth2AccessToken = new OAuth2AccessToken(OAuth2AccessToken.TokenType.BEARER, accessToken, issuedAt, expireAt);

        String refreshToken = "secret-refresh-token";
        OAuth2RefreshToken oAuth2RefreshToken = new OAuth2RefreshToken(refreshToken, issuedAt);


        OAuth2AuthorizedClient authorizedClient = new OAuth2AuthorizedClient(clientRegistration, googleAuth.getName(), oAuth2AccessToken, oAuth2RefreshToken);

        encryptedClientService.saveAuthorizedClient(authorizedClient, googleAuth);

        byte[] rawDBTokenBytes = jdbcTemplate.queryForObject("SELECT access_token_value FROM movie_tracker_schema.oauth2_authorized_client WHERE principal_name = ?", byte[].class, googleAuth.getName());

        assertThat(rawDBTokenBytes).isNotNull();

        String rawToken = new String(rawDBTokenBytes, StandardCharsets.UTF_8);

        assertThat(rawToken).isNotEqualTo("secret-access-token");

        byte[] rawDBRefreshToken = jdbcTemplate.queryForObject("SELECT refresh_token_value FROM movie_tracker_schema.oauth2_authorized_client WHERE principal_name = ?", byte[].class, googleAuth.getName());

        assertThat(rawDBRefreshToken).isNotNull();

        String rawRefreshToken = new String(rawDBRefreshToken, StandardCharsets.UTF_8);

        assertThat(rawRefreshToken).isNotEqualTo(refreshToken);
    }

    @Test
    void shouldLoadAuthorizedClientAndDecryptTokens() {
        ClientRegistration clientRegistration = clientRegistrationRepository.findByRegistrationId("google");
        Authentication googleAuth = createGoogleAuthentication();
        String accessToken = "secret-access-token";
        Instant issuedAt = Instant.now();
        Instant expireAt = issuedAt.plusSeconds(600);
        OAuth2AccessToken oAuth2AccessToken = new OAuth2AccessToken(OAuth2AccessToken.TokenType.BEARER, accessToken, issuedAt, expireAt);

        String refreshToken = "secret-refresh-token";
        OAuth2RefreshToken oAuth2RefreshToken = new OAuth2RefreshToken(refreshToken, issuedAt);


        OAuth2AuthorizedClient authorizedClient = new OAuth2AuthorizedClient(clientRegistration, googleAuth.getName(), oAuth2AccessToken, oAuth2RefreshToken);

        encryptedClientService.saveAuthorizedClient(authorizedClient, googleAuth);

        OAuth2AuthorizedClient savedAuthorizedClient = encryptedClientService.loadAuthorizedClient(clientRegistration.getRegistrationId(), googleAuth.getName());

        assertThat(savedAuthorizedClient).isNotNull();

        String savedAccessToken = savedAuthorizedClient.getAccessToken().getTokenValue();
        String savedRefreshToken = savedAuthorizedClient.getRefreshToken().getTokenValue();

        assertThat(accessToken).doesNotContain(savedAccessToken);
        assertThat(refreshToken).doesNotContain(savedRefreshToken);
    }

    @Test
    void shouldReturnNullWhenAuthorizedClientDoesNotExist() {
        ClientRegistration clientRegistration = clientRegistrationRepository.findByRegistrationId("google");
        Authentication googleAuth = createGoogleAuthentication();

        OAuth2AuthorizedClient returnedAuthorizedClient = encryptedClientService.loadAuthorizedClient(clientRegistration.getRegistrationId(), googleAuth.getName());

        assertThat(returnedAuthorizedClient).isNull();
    }

    @Test
    void shouldSaveAuthorizedClientWithoutRefreshToken() {
        ClientRegistration clientRegistration = clientRegistrationRepository.findByRegistrationId("google");
        Authentication googleAuth = createGoogleAuthentication();
        String accessToken = "secret-access-token";
        Instant issuedAt = Instant.now();
        Instant expireAt = issuedAt.plusSeconds(600);
        OAuth2AccessToken oAuth2AccessToken = new OAuth2AccessToken(OAuth2AccessToken.TokenType.BEARER, accessToken, issuedAt, expireAt);

        OAuth2AuthorizedClient authorizedClient = new OAuth2AuthorizedClient(clientRegistration, googleAuth.getName(), oAuth2AccessToken, null);

        encryptedClientService.saveAuthorizedClient(authorizedClient, googleAuth);

        OAuth2AuthorizedClient savedAuthorizedClient = encryptedClientService.loadAuthorizedClient(clientRegistration.getRegistrationId(), googleAuth.getName());

        assertThat(savedAuthorizedClient).isNotNull();

        String savedAccessToken = savedAuthorizedClient.getAccessToken().getTokenValue();

        OAuth2RefreshToken savedRefreshToken = savedAuthorizedClient.getRefreshToken();

        assertThat(savedAccessToken)
                .isNotNull()
                .isEqualTo(accessToken);

        assertThat(savedRefreshToken).isNull();
    }
}