package com.example.movieapi.service;

import com.example.movieapi.entity.AppUser;
import com.example.movieapi.entity.Provider;
import com.example.movieapi.repository.*;
import jakarta.transaction.Transactional;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.stereotype.Service;

@Service
public class AccountDataDeletionService {

    private final UserRepository userRepository;
    private final CollectionRepository collectionRepository;
    private final WatchedMovieRepository watchedMovieRepository;
    private final MovieSubscriptionRepository subscriptionRepository;
    private final ConfirmationTokenRepository confirmationTokenRepository;
    private final PasswordResetTokenRepository resetTokenRepository;
    private final OAuth2AuthorizedClientService authorizedClientService;

    public AccountDataDeletionService(UserRepository userRepository, CollectionRepository collectionRepository, WatchedMovieRepository watchedMovieRepository, MovieSubscriptionRepository subscriptionRepository, ConfirmationTokenRepository confirmationTokenRepository, PasswordResetTokenRepository resetTokenRepository, OAuth2AuthorizedClientService authorizedClientService) {
        this.userRepository = userRepository;
        this.collectionRepository = collectionRepository;
        this.watchedMovieRepository = watchedMovieRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.confirmationTokenRepository = confirmationTokenRepository;
        this.resetTokenRepository = resetTokenRepository;
        this.authorizedClientService = authorizedClientService;
    }

    @Transactional
    public void deleteAccountData(Long userId) {
        // Load the actual user
        AppUser user = userRepository.findById(userId)
                .orElseThrow(() -> new UsernameNotFoundException("User with ID:" + userId + " not found."));

        // Remove Google authorized client if applicable
        if (user.getProvider() == Provider.GOOGLE)  {
            authorizedClientService.removeAuthorizedClient("google", user.getProviderId());
        }

        // Delete collections
        collectionRepository.deleteAllByOwner(user);

        // Delete watched movie history
        watchedMovieRepository.deleteAllByUser(user);

        // Delete subscriptions
        subscriptionRepository.deleteAllByUser(user);

        // Delete confirmation tokens
        confirmationTokenRepository.deleteAllByUser(user);

        // Delete password reset tokens
        resetTokenRepository.deleteAllByUser(user);

        // Delete user
        userRepository.deleteById(userId);
    }
}
