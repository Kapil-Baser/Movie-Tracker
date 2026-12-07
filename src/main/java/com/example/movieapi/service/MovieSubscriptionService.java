package com.example.movieapi.service;

import com.example.movieapi.entity.AppUser;
import com.example.movieapi.entity.Movie;
import com.example.movieapi.entity.MovieSubscription;
import com.example.movieapi.repository.MovieSubscriptionRepository;
import com.example.movieapi.repository.UserRepository;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class MovieSubscriptionService {

    private final MovieSubscriptionRepository subscriptionRepository;
    private final MovieService movieService;
    private final UserRepository userRepository;

    @Autowired
    public MovieSubscriptionService(MovieSubscriptionRepository subscriptionRepository, MovieService movieService, UserRepository userRepository) {
        this.subscriptionRepository = subscriptionRepository;
        this.movieService = movieService;
        this.userRepository = userRepository;
    }

    @Transactional
    public boolean toggleSubscription(Long userId, Long movieId) {
        AppUser user = userRepository.getReferenceById(userId);
        Movie movie = movieService.getMovieById(movieId);

        Optional<MovieSubscription> optMovieSubscription = subscriptionRepository.findByUserAndMovie(user, movie);

        if (optMovieSubscription.isPresent()) {
            subscriptionRepository.delete(optMovieSubscription.get());
            return false;
        } else {
            MovieSubscription movieSubscription = MovieSubscription.builder()
                    .user(user)
                    .movie(movie)
                    .subscribedAt(LocalDateTime.now())
                    .notified(false)
                    .build();
            subscriptionRepository.save(movieSubscription);
            return true;
        }
    }


    public Set<Long> getSubscribedMovieIds(Long userId) {
        List<Movie> subscribedMovies = subscriptionRepository.findAllSubscribedMoviesByUser(userId);

        return subscribedMovies.stream()
                .map(Movie::getId)
                .collect(Collectors.toSet());
    }
}
