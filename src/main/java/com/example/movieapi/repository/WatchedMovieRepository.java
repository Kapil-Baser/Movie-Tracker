package com.example.movieapi.repository;

import com.example.movieapi.entity.AppUser;
import com.example.movieapi.entity.Movie;
import com.example.movieapi.entity.WatchedMovie;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface WatchedMovieRepository extends JpaRepository<WatchedMovie, Long> {

    List<WatchedMovie> findByUserIdOrderByWatchedAtDesc(Long userId);

    @Query("SELECT wm.movie FROM WatchedMovie wm WHERE wm.user.id = :userId")
    List<Movie> findAllWatchedMoviesByUser(@Param("userId") Long userId);

    Optional<WatchedMovie> findByUserAndMovie(AppUser user, Movie movie);

    void deleteByUserAndMovieId(AppUser user, Long movieId);

    @Query("SELECT wm FROM WatchedMovie wm WHERE wm.user = :user AND wm.watchedAt BETWEEN :startDate AND :endDate")
    List<WatchedMovie> findByUserAndWatchedAt(@Param("user") AppUser user, @Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

    @Query("SELECT Count(wm.movie) FROM WatchedMovie wm WHERE wm.user = :user AND wm.watchedAt BETWEEN :startDate AND :endDate")
    int findCountByUserAndWatchedAt(@Param("user") AppUser user, @Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

    void deleteAllByUser(AppUser user);
}
