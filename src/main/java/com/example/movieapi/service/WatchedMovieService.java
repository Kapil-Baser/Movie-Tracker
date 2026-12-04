package com.example.movieapi.service;

import com.example.movieapi.dto.ChangeWatchedAtDateDto;
import com.example.movieapi.dto.WatchedMovieDto;
import com.example.movieapi.entity.AppUser;
import com.example.movieapi.entity.Movie;
import com.example.movieapi.entity.WatchedMovie;
import com.example.movieapi.repository.UserRepository;
import com.example.movieapi.repository.WatchedMovieRepository;
import com.example.movieapi.utility.FormatUtil;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class WatchedMovieService {

    private final WatchedMovieRepository watchedMovieRepository;
    private final MovieService movieService;
    private final UserRepository userRepository;

    @Autowired
    public WatchedMovieService(WatchedMovieRepository watchedMovieRepository, MovieService movieService, UserRepository userRepository) {
        this.watchedMovieRepository = watchedMovieRepository;
        this.movieService = movieService;
        this.userRepository = userRepository;
    }

    public boolean toggleWatched(Long userId, Long movieId) {
        AppUser user = userRepository.getReferenceById(userId);
        Movie movie = movieService.getMovieById(movieId);

        return watchedMovieRepository.findByUserAndMovie(user, movie)
                .map(this::markUnwatched)
                .orElseGet(() -> markWatched(user, movie));
    }

    private boolean markUnwatched(WatchedMovie movie) {
        watchedMovieRepository.delete(movie);
        return false;
    }

    private boolean markWatched(AppUser user, Movie movie) {
        WatchedMovie watchedMovie = WatchedMovie.builder()
                .user(user)
                .movie(movie)
                .watchedAt(LocalDateTime.now())
                .build();

        watchedMovieRepository.save(watchedMovie);
        return true;
    }

    public Map<LocalDate, List<WatchedMovieDto>> getWatchedMovies(Long userId) {
        List<WatchedMovie> watchedMovies = watchedMovieRepository.findByUserIdOrderByWatchedAtDesc(userId);
        if (watchedMovies.isEmpty()) {
            return Collections.emptyMap();
        }

        List<WatchedMovieDto> watchedMoviesDto = watchedMovies.stream()
                .map(watchedMovie -> {
                    Movie movie = watchedMovie.getMovie();
                    return WatchedMovieDto.builder()
                            .title(movie.getTitle())
                            .posterPath(movie.getPosterPath())
                            .movieId(String.valueOf(movie.getId()))
                            .watchedAt(watchedMovie.getWatchedAt().toLocalDate())
                            .releaseDate(FormatUtil.formatReleaseDate(movie.getReleaseDate()))
                            .genres(movie.getTmdbGenres())
                            .certification(movie.getCertification())
                            .runtime(FormatUtil.formatRuntime(movie.getRuntime()))
                            .rating(movie.getRating())
                            .votes(movie.getVotes())
                            .build();
                })
                .toList();

        // By default, it was not returning the map in descending order
        return watchedMoviesDto.stream()
                .collect(Collectors.groupingBy(WatchedMovieDto::getWatchedAt, LinkedHashMap::new, Collectors.toList()));
    }

    public Set<Long> getWatchedMoviesIds(Long userId) {
        List<Movie> watchedMovies = watchedMovieRepository.findAllWatchedMoviesByUser(userId);

        return watchedMovies.stream()
                .map(Movie::getId)
                .collect(Collectors.toSet());
    }

    @Transactional
    public void markAsUnwatched(Long userId, Long movieId) {
        AppUser user = userRepository.getReferenceById(userId);
        watchedMovieRepository.deleteByUserAndMovieId(user, movieId);
    }

    public int getWatchedMoviesCount(Long userId, LocalDate watchedAtDate) {
        AppUser user = userRepository.getReferenceById(userId);
        LocalDateTime startDate = watchedAtDate.atStartOfDay();
        LocalDateTime endDate = watchedAtDate.plusDays(1).atStartOfDay();

        return watchedMovieRepository.findCountByUserAndWatchedAt(user, startDate, endDate);
    }

    @Transactional
    public void updateWatchedAt(Long userId, ChangeWatchedAtDateDto dto) {
        AppUser user = userRepository.getReferenceById(userId);
        LocalDateTime startDate = dto.getOldWatchedDate().atStartOfDay();
        LocalDateTime endDate = dto.getOldWatchedDate().plusDays(1).atStartOfDay();

        LocalDateTime newWatchedAt = dto.getNewWatchedDate().atTime(LocalTime.now());

        List<WatchedMovie> watchedMovies = watchedMovieRepository.findByUserAndWatchedAt(user, startDate, endDate);

        watchedMovies.forEach(wm -> {
            wm.setWatchedAt(newWatchedAt);
            watchedMovieRepository.save(wm);
        });
    }

    public void addMovieToWatchedMovies(AppUser user, Movie movie) {
        WatchedMovie watchedMovie = watchedMovieRepository.findByUserAndMovie(user, movie)
                .map( existing -> {
                    existing.setWatchedAt(LocalDateTime.now());
                    return existing;
                })
                .orElseGet(() ->
                    WatchedMovie.builder()
                            .user(user)
                            .movie(movie)
                            .watchedAt(LocalDateTime.now())
                            .build());

        watchedMovieRepository.save(watchedMovie);
    }
}
