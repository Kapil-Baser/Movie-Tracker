package com.example.movieapi.service;

import com.example.movieapi.entity.AppUser;
import com.example.movieapi.entity.Provider;
import com.example.movieapi.exception.GoogleTokenRevocationFailedException;
import com.example.movieapi.repository.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class AccountDeletionService {

    private final AccountDataDeletionService accountDataDeletionService;
    private final GoogleTokenRevocationService tokenRevocationService;
    private final UserRepository userRepository;

    public AccountDeletionService(AccountDataDeletionService accountDataDeletionService, GoogleTokenRevocationService tokenRevocationService, UserRepository userRepository) {
        this.accountDataDeletionService = accountDataDeletionService;
        this.tokenRevocationService = tokenRevocationService;
        this.userRepository = userRepository;
    }

    public void deleteUserAccount(Long userId) {
        // Load the user
        AppUser user = userRepository.findById(userId)
                .orElseThrow(() -> new UsernameNotFoundException("User with ID: " + userId + " not found."));

        // Check if user is a Google user and if so then capture the access/refresh token
        String googleToken = null;
        if (user.getProvider() == Provider.GOOGLE) {
            googleToken = tokenRevocationService.getGoogleToken(user.getProviderId());
        }

        // Invoke the Google authorization if user is Google user
        if (googleToken != null) {
            try {
                tokenRevocationService.revokeAuthorization(googleToken);
            } catch (GoogleTokenRevocationFailedException e) {
                log.warn("Google authorization revocation failed.", e);
            }
        }

        // Delete the local account related data
        accountDataDeletionService.deleteAccountData(userId);
    }
}
