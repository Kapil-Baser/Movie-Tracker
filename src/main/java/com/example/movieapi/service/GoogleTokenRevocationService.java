package com.example.movieapi.service;

import com.example.movieapi.exception.GoogleOAuthError;
import com.example.movieapi.exception.GoogleTokenRevocationFailedException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.OAuth2RefreshToken;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.ObjectMapper;


@Service
@Slf4j
public class GoogleTokenRevocationService {

    private final RestClient googleRestClient;
    private final OAuth2AuthorizedClientService authorizedClientService;
    private final ObjectMapper objectMapper;

    public GoogleTokenRevocationService(@Qualifier("googleOAuthRestClient") RestClient googleRestClient, OAuth2AuthorizedClientService authorizedClientService, ObjectMapper objectMapper) {
        this.googleRestClient = googleRestClient;
        this.authorizedClientService = authorizedClientService;
        this.objectMapper = objectMapper;
    }

    public String getGoogleToken(String googleSubject) {
        if (googleSubject == null || googleSubject.isBlank()) {
            log.info("Google Subject is null or empty.");
            return null;
        }
        OAuth2AuthorizedClient authorizedClient = authorizedClientService.loadAuthorizedClient("google", googleSubject);
        if (authorizedClient == null) {
            log.info("AuthorizedClient is missing, nothing to revoke");
            return null;
        }

        OAuth2AccessToken oAuth2AccessToken = authorizedClient.getAccessToken();
        OAuth2RefreshToken oAuth2RefreshToken = authorizedClient.getRefreshToken();
        if (oAuth2RefreshToken != null && oAuth2RefreshToken.getTokenValue() != null && !oAuth2RefreshToken.getTokenValue().isBlank()) {

            return oAuth2RefreshToken.getTokenValue();
        } else if (oAuth2AccessToken != null && oAuth2AccessToken.getTokenValue() != null && !oAuth2AccessToken.getTokenValue().isBlank()) {

            return oAuth2AccessToken.getTokenValue();
        } else {
            log.info("No Google access or refresh token available for revocation.");
            return null;
        }
    }

    public void revokeAuthorization(String googleToken) {
        if (googleToken == null || googleToken.isBlank()) {
            log.info("Google token is null or empty.");
            return;
        }

        MultiValueMap<String, String> formData = new LinkedMultiValueMap<>();
        formData.add("token", googleToken);

        try {
            googleRestClient.post()
                    .uri("/revoke")
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(formData)
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, (request, response) -> {
                        HttpStatusCode status = response.getStatusCode();

                        GoogleOAuthError errorBody = objectMapper.readValue(response.getBody(), GoogleOAuthError.class);

                        String errorCode = errorBody.error();

                        if ("invalid_token".equals(errorCode)) {
                            log.info("Google token is already invalid or revoked.");
                            return;
                        }

                        throw new GoogleTokenRevocationFailedException(
                                "Google rejected token revocation. HTTP status: "
                                        + status + ", error code: " + errorCode);
                    })
                    .toBodilessEntity();

        } catch (GoogleTokenRevocationFailedException e) {
            throw e;
        } catch (RestClientException e) {
            throw new GoogleTokenRevocationFailedException(
                    "Unable to communicate with Google's token revocation endpoint.", e);
        }
    }
}
