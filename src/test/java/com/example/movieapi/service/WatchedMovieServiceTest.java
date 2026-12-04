package com.example.movieapi.service;

import com.example.movieapi.dto.ChangeWatchedAtDateDto;
import com.example.movieapi.dto.WatchedMovieDto;
import com.example.movieapi.entity.AppUser;
import com.example.movieapi.entity.Movie;
import com.example.movieapi.entity.WatchedMovie;
import com.example.movieapi.model.AuthenticatedUser;
import com.example.movieapi.repository.UserRepository;
import com.example.movieapi.repository.WatchedMovieRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WatchedMovieServiceTest {

    AppUser user;
    AuthenticatedUser authenticatedUser;

    @Mock
    WatchedMovieRepository watchedMovieRepository;
    @Mock
    MovieService movieService;
    @Mock
    UserRepository userRepository;
    @InjectMocks
    WatchedMovieService watchedMovieService;

    @BeforeEach
    void setUp() {
        user = new AppUser();
        user.setId(1L);
        authenticatedUser = new AuthenticatedUser(user);
    }

    @Test
    void toggleWatched_shouldCreateRecord_whenMovieNotYetWatched() {
        Long  movieId = 1L;
        Movie movie = new Movie();
        movie.setId(movieId);

        when(userRepository.getReferenceById(user.getId())).thenReturn(user);

        when(movieService.getMovieById(movieId)).thenReturn(movie);

        when(watchedMovieRepository.findByUserAndMovie(user, movie)).thenReturn(Optional.empty());

        boolean result = watchedMovieService.toggleWatched(user.getId(), movieId);

        assertThat(result).isTrue();

        ArgumentCaptor<WatchedMovie> captor = ArgumentCaptor.forClass(WatchedMovie.class);

        verify(watchedMovieRepository).save(captor.capture());

        WatchedMovie watchedMovie = captor.getValue();

        assertThat(watchedMovie).isNotNull();
        assertThat(watchedMovie.getMovie()).isEqualTo(movie);
        assertThat(watchedMovie.getUser()).isEqualTo(user);
        assertThat(watchedMovie.getWatchedAt()).isNotNull();

        verify(watchedMovieRepository, never()).delete(watchedMovie);
    }

    @Test
    void toggleWatched_shouldDeleteRecord_whenAlreadyWatched() {
        Long  movieId = 1L;
        Movie movie = new Movie();
        movie.setId(movieId);

        WatchedMovie watchedMovie = new WatchedMovie();
        watchedMovie.setMovie(movie);
        watchedMovie.setUser(user);

        when(movieService.getMovieById(movieId)).thenReturn(movie);

        when(userRepository.getReferenceById(user.getId())).thenReturn(user);

        when(watchedMovieRepository.findByUserAndMovie(user, movie)).thenReturn(Optional.of(watchedMovie));

        boolean result = watchedMovieService.toggleWatched(user.getId(), movieId);

        assertThat(result).isFalse();
        verify(watchedMovieRepository).delete(watchedMovie);
        verify(watchedMovieRepository, never()).save(watchedMovie);
    }

    @Test
    void toggleWatched_shouldPropagateException_whenMovieNotFound() {

        when(movieService.getMovieById(anyLong())).thenThrow(RuntimeException.class);

        assertThatThrownBy(() -> watchedMovieService.toggleWatched(20L, 1L)).isInstanceOf(RuntimeException.class);

        verifyNoInteractions(watchedMovieRepository);
    }

    @Test
    void getWatchedMovies_shouldReturnEmptyMap_whenUserHasNoWatchedMovies() {

        when(watchedMovieRepository.findByUserIdOrderByWatchedAtDesc(authenticatedUser.getUser().getId())).thenReturn(Collections.emptyList());

        Map<LocalDate, List<WatchedMovieDto>> watchedMovies = watchedMovieService.getWatchedMovies(user.getId());

        assertThat(watchedMovies).isEmpty();
    }

    @Test
    void getWatchedMovies_shouldMapEntityToDtoCorrectly() {

        Movie movie = new Movie();
        movie.setId(1L);
        movie.setTitle("title");
        movie.setPosterPath("/path/to/image");
        movie.setRuntime(139);
        movie.setTmdbGenres(Set.of("Action", "Drama"));
        movie.setRating(BigDecimal.valueOf(8.0));
        movie.setCertification("R");
        movie.setReleaseDate(LocalDate.of(2025, 12, 10));
        movie.setVotes(999L);

        WatchedMovie watchedMovie = new WatchedMovie();
        watchedMovie.setMovie(movie);
        watchedMovie.setUser(authenticatedUser.getUser());
        watchedMovie.setWatchedAt(LocalDateTime.of(LocalDate.now(), LocalTime.MIDNIGHT));

        when(watchedMovieRepository.findByUserIdOrderByWatchedAtDesc(authenticatedUser.getUser().getId())).thenReturn(List.of(watchedMovie));

        Map<LocalDate, List<WatchedMovieDto>> watchedMovies = watchedMovieService.getWatchedMovies(authenticatedUser.getUser().getId());

        assertThat(watchedMovies).isNotEmpty();

        WatchedMovieDto watchedMovieDto = watchedMovies.get(watchedMovie.getWatchedAt().toLocalDate()).getFirst();

        assertThat(watchedMovieDto.getTitle()).isEqualTo(movie.getTitle());
        assertThat(watchedMovieDto.getPosterPath()).isEqualTo(movie.getPosterPath());
        assertThat(watchedMovieDto.getRating()).isEqualTo(movie.getRating());
        assertThat(watchedMovieDto.getCertification()).isEqualTo(movie.getCertification());
        assertThat(watchedMovieDto.getReleaseDate()).isEqualTo("Dec 10, 2025");
        assertThat(watchedMovieDto.getRuntime()).isEqualTo("2h 19min");
        assertThat(watchedMovieDto.getWatchedAt()).isEqualTo(watchedMovie.getWatchedAt().toLocalDate());
        assertThat(watchedMovieDto.getGenres()).isEqualTo(movie.getTmdbGenres());
        assertThat(watchedMovieDto.getVotes()).isEqualTo(movie.getVotes());
        assertThat(watchedMovieDto.getMovieId()).isEqualTo(String.valueOf(watchedMovie.getMovie().getId()));
    }

    @Test
    void getWatchedMovies_shouldGroupByWatchedDate() {

        Movie movie = new Movie();
        movie.setId(1L);
        movie.setTitle("title");
        movie.setPosterPath("/path/to/image");
        movie.setRuntime(139);
        movie.setTmdbGenres(Set.of("Action", "Drama"));
        movie.setRating(BigDecimal.valueOf(8.0));
        movie.setCertification("R");
        movie.setReleaseDate(LocalDate.of(2025, 12, 10));
        movie.setVotes(999L);

        WatchedMovie watchedMovie1 = new WatchedMovie();
        watchedMovie1.setMovie(movie);
        watchedMovie1.setUser(authenticatedUser.getUser());
        watchedMovie1.setWatchedAt(LocalDateTime.of(LocalDate.of(2025, 12, 10), LocalTime.MIDNIGHT));

        WatchedMovie watchedMovie2 = new WatchedMovie();
        watchedMovie2.setMovie(movie);
        watchedMovie2.setUser(authenticatedUser.getUser());
        watchedMovie2.setWatchedAt(LocalDateTime.of(LocalDate.of(2025, 12, 10), LocalTime.MIDNIGHT));

        WatchedMovie watchedMovie3 = new WatchedMovie();
        watchedMovie3.setMovie(movie);
        watchedMovie3.setUser(authenticatedUser.getUser());
        watchedMovie3.setWatchedAt(LocalDateTime.of(LocalDate.of(2025, 12, 12), LocalTime.MIDNIGHT));

        when(watchedMovieRepository.findByUserIdOrderByWatchedAtDesc(authenticatedUser.getUser().getId())).thenReturn(List.of(watchedMovie1, watchedMovie2, watchedMovie3));

        Map<LocalDate, List<WatchedMovieDto>> watchedMovies = watchedMovieService.getWatchedMovies(user.getId());

        assertThat(watchedMovies).isNotEmpty()
                .containsKeys(LocalDate.of(2025, 12, 10), LocalDate.of(2025, 12, 12));

        List<WatchedMovieDto> watchedList1 = watchedMovies.get(LocalDate.of(2025, 12, 10));
        List<WatchedMovieDto> watchedList2 = watchedMovies.get(LocalDate.of(2025, 12, 12));

        assertThat(watchedList1).hasSize(2);
        assertThat(watchedList2).hasSize(1);
    }

    @Test
    void getWatchedMoviesIds_shouldReturnEmptySet_whenNoneWatched() {

        when(watchedMovieRepository.findAllWatchedMoviesByUser(user.getId())).thenReturn(new ArrayList<>());

        Set<Long> watchedMoviesIds = watchedMovieService.getWatchedMoviesIds(user.getId());

        assertThat(watchedMoviesIds).isEmpty();
    }

    @Test
    void getWatchedMoviesIds_shouldReturnMovieIds() {
        Movie movie = new Movie();
        movie.setId(1L);

        Movie  movie2 = new Movie();
        movie2.setId(2L);

        when(watchedMovieRepository.findAllWatchedMoviesByUser(user.getId())).thenReturn(List.of(movie, movie2));

        Set<Long> watchedMoviesIds = watchedMovieService.getWatchedMoviesIds(user.getId());

        assertThat(watchedMoviesIds).hasSize(2).containsExactlyInAnyOrder(1L, 2L);
    }

    @Test
    void markAsUnwatched_shouldCallRepositoryDelete() {
        Long movieId = 1L;

        when(userRepository.getReferenceById(user.getId())).thenReturn(user);

        watchedMovieService.markAsUnwatched(user.getId(), movieId);

        verify(watchedMovieRepository).deleteByUserAndMovieId(user, movieId);
    }

    @Test
    void getWatchedMoviesCount_shouldCallRepositoryWithCorrectDateRange() {
        LocalDate watchedAtDate =  LocalDate.of(2025, 12, 10);

        when(userRepository.getReferenceById(user.getId())).thenReturn(user);

        watchedMovieService.getWatchedMoviesCount(user.getId(), watchedAtDate);

        ArgumentCaptor<LocalDateTime> startDateCaptor = ArgumentCaptor.forClass(LocalDateTime.class);
        ArgumentCaptor<LocalDateTime> endDateCaptor = ArgumentCaptor.forClass(LocalDateTime.class);

        verify(watchedMovieRepository).findCountByUserAndWatchedAt(any(AppUser.class), startDateCaptor.capture(), endDateCaptor.capture());

        LocalDateTime startDate = startDateCaptor.getValue();
        LocalDateTime endDate = endDateCaptor.getValue();

        assertThat(startDate).isEqualTo(LocalDateTime.of(LocalDate.of(2025, 12, 10), LocalTime.MIDNIGHT));
        assertThat(endDate).isEqualTo(LocalDateTime.of(LocalDate.of(2025, 12, 11), LocalTime.MIDNIGHT));
    }

    @Test
    void getWatchedMoviesCount_shouldReturnRepositoryResult() {

        when(userRepository.getReferenceById(user.getId())).thenReturn(user);

        when(watchedMovieRepository.findCountByUserAndWatchedAt(any(AppUser.class), any(LocalDateTime.class), any(LocalDateTime.class))).thenReturn(5);

        int result = watchedMovieService.getWatchedMoviesCount(user.getId(), LocalDate.of(2025, 12, 10));

        assertThat(result).isEqualTo(5);
    }

    @Test
    void updateWatchedAt_shouldUpdateWatchedDateForAllMoviesFound() {
        LocalDate oldDate = LocalDate.of(2026, 9, 20);
        LocalDate newDate = LocalDate.of(2026, 9, 15);

        ChangeWatchedAtDateDto dto = new ChangeWatchedAtDateDto(oldDate, newDate);

        WatchedMovie movie1 = new WatchedMovie();
        WatchedMovie movie2 = new WatchedMovie();

        when(userRepository.getReferenceById(user.getId())).thenReturn(user);

        when(watchedMovieRepository.findByUserAndWatchedAt(user, oldDate.atStartOfDay(), oldDate.plusDays(1).atStartOfDay()))
                .thenReturn(List.of(movie1, movie2));

        watchedMovieService.updateWatchedAt(user.getId(), dto);

        assertThat(movie1.getWatchedAt()).isNotNull();
        assertThat(movie2.getWatchedAt()).isNotNull();

        assertThat(movie1.getWatchedAt().toLocalDate()).isEqualTo(newDate);
        assertThat(movie2.getWatchedAt().toLocalDate()).isEqualTo(newDate);

        verify(watchedMovieRepository).save(movie1);
        verify(watchedMovieRepository).save(movie2);
    }

    @Test
    void updateWatchedAt_shouldFindMoviesWithinOldWatchedDate() {
        LocalDate oldDate = LocalDate.of(2026, 9, 10);
        LocalDate newDate = LocalDate.of(2026, 9, 15);

        ChangeWatchedAtDateDto dto =
                new ChangeWatchedAtDateDto(oldDate, newDate);

        when(userRepository.getReferenceById(user.getId())).thenReturn(user);

        when(watchedMovieRepository.findByUserAndWatchedAt(
                any(),
                any(),
                any()
        )).thenReturn(Collections.emptyList());

        watchedMovieService.updateWatchedAt(user.getId(), dto);

        verify(watchedMovieRepository).findByUserAndWatchedAt(
                user,
                oldDate.atStartOfDay(),
                oldDate.plusDays(1).atStartOfDay()
        );
    }

    @Test
    void updateWatchedAt_shouldNotSaveAnythingWhenNoMoviesAreFound() {
        LocalDate oldDate = LocalDate.of(2026, 9, 10);
        LocalDate newDate = LocalDate.of(2026, 9, 15);

        ChangeWatchedAtDateDto dto =
                new ChangeWatchedAtDateDto(oldDate, newDate);

        when(userRepository.getReferenceById(user.getId())).thenReturn(user);

        when(watchedMovieRepository.findByUserAndWatchedAt(
                eq(user),
                any(),
                any()
        )).thenReturn(Collections.emptyList());

        watchedMovieService.updateWatchedAt(user.getId(), dto);

        verify(watchedMovieRepository, never()).save(any());
    }
}