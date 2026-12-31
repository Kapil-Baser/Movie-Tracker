package com.example.movieapi.controller;

import com.example.movieapi.configuration.SecurityConfig;
import com.example.movieapi.dto.*;
import com.example.movieapi.service.CustomOidcUserService;
import com.example.movieapi.service.MovieSyncService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.RequestBuilder;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AdminController.class)
@Import(SecurityConfig.class)
@AutoConfigureMockMvc
class AdminControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CustomOidcUserService customOidcUserService;

    @MockitoBean
    private MovieSyncService movieSyncService;

    private List<MovieDto> createMovieDtoList() {
        MovieDto projectHailMaryDto = new MovieDto(1L,
                "Project Hail Mary",
                "Project Hail Mary overview", Set.of("Adventure", "Science-Fiction"),
                BigDecimal.valueOf(5.5), 5104L,
                null, "2026-03-15", "157", "Project Hail Mary tagline",
                "tt12042730", null);

        MovieDto Scream7Dto = new MovieDto(2L,
                "Scream 7",
                "Scream 7 overview", Set.of("Horror", "Crime"),
                BigDecimal.valueOf(5.6), 2558L,
                "2026-03-31", "2026-02-25", "114", "Scream 7 tagline",
                "tt27047903", null);

        return List.of(projectHailMaryDto, Scream7Dto);
    }

    @Test
    void getToken_returns401_whenNoUserIsProvided() throws Exception {
        RequestBuilder request = get("/api/v1/admin/movie");
        mockMvc.perform(request)
                .andExpect(status().isUnauthorized());

    }

    @Test
    void getToken_returns200_whenUserIsProvided() throws Exception {
        mockMvc.perform(get("/api/v1/admin/movie")
                        .with(user("admin")
                                .roles("ADMIN")))
                .andExpect(status().isOk());
    }

    @Test
    void syncReleaseDates_shouldSyncReleaseDates() throws Exception {
        mockMvc.perform(put("/api/v1/admin/movie/sync-release-dates")
                        .with(user("admin")
                                .roles("ADMIN"))
                        .with(csrf()))
                .andExpect(content().string("Synced release dates"))
                .andExpect(status().isOk());

        verify(movieSyncService, times(1)).fetchAndSyncDigitalReleaseDates();
    }

    @Test
    void syncNowPlayingCollectionFromTmdb_returnsNoContentWhenSyncingIsNotPossible() throws Exception {
        TmdbSyncCollectionSummary summary = TmdbSyncCollectionSummary.builder()
                .totalFetchedFromTmdb(0)
                .alreadyInDatabase(0)
                .newlySaved(0)
                .movies(List.of())
                .build();

        when(movieSyncService.syncNowPlayingCollectionFromTmdb(1)).thenReturn(summary);

        mockMvc.perform(post("/api/v1/admin/movie/now-playing/{page_no}", 1).with(csrf())
                .with(user("admin")
                        .roles("ADMIN")))
                .andExpect(status().isNoContent());

        verify(movieSyncService, times(1)).syncNowPlayingCollectionFromTmdb(1);
    }

    @Test
    void syncUpcomingCollectionFromTmdb_returnsSummaryDtoWhenSuccess() throws Exception  {
        List<MovieDto> movieDtos = createMovieDtoList();

        TmdbSyncCollectionSummary summary = TmdbSyncCollectionSummary.builder()
                .totalFetchedFromTmdb(2)
                .alreadyInDatabase(0)
                .newlySaved(2)
                .movies(movieDtos)
                .build();

        when(movieSyncService.syncUpcomingCollectionFromTmdb(1)).thenReturn(summary);

        mockMvc.perform(post("/api/v1/admin/movie/upcoming/{page_no}", 1)
                .with(csrf())
                .with(user("admin")
                        .roles("ADMIN")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalFetchedFromTmdb").value(2))
                .andExpect(jsonPath("$.alreadyInDatabase").value(0))
                .andExpect(jsonPath("$.newlySaved").value(2))
                .andExpect(jsonPath("$.movies", hasSize(2)));

        verify(movieSyncService, times(1)).syncUpcomingCollectionFromTmdb(1);
    }

    @Test
    void syncNowPlayingCollectionFromTmdb_returnsCreatedWhenSyncingIsPossible() throws Exception {
        List<MovieDto> movieDtos = createMovieDtoList();

        TmdbSyncCollectionSummary summary = TmdbSyncCollectionSummary.builder()
                .totalFetchedFromTmdb(2)
                .alreadyInDatabase(0)
                .newlySaved(2)
                .movies(movieDtos)
                .build();

        when(movieSyncService.syncNowPlayingCollectionFromTmdb(1)).thenReturn(summary);

        mockMvc.perform(post("/api/v1/admin/movie/now-playing/{page_no}", 1)
                .with(csrf())
                .with(user("admin").roles("ADMIN")))
                .andExpect(jsonPath("$.totalFetchedFromTmdb").value(2))
                .andExpect(jsonPath("$.alreadyInDatabase").value(0))
                .andExpect(jsonPath("$.newlySaved").value(2))
                .andExpect(jsonPath("$.movies", hasSize(2)))
                .andExpect(status().isCreated());

        verify(movieSyncService, times(1)).syncNowPlayingCollectionFromTmdb(1);
    }

    @Test
    void trendingMoviesFromTrakt_returnsNoContentWhenAlreadySynced() throws Exception {
        when(movieSyncService.syncTrendingMoviesFromTrakt()).thenReturn(List.of());

        mockMvc.perform(post("/api/v1/admin/movie/trending")
                        .with(csrf())
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isNoContent());

        verify(movieSyncService, times(1)).syncTrendingMoviesFromTrakt();
    }

    @Test
    void trendingMoviesFromTrakt_returnsCreatedWhenPossible() throws Exception {

        List<MovieDto> movieDtoList = createMovieDtoList();

        doReturn(movieDtoList).when(movieSyncService).syncTrendingMoviesFromTrakt();

        mockMvc.perform(post("/api/v1/admin/movie/trending")
                .with(csrf())
                .with(user("admin").roles("ADMIN")))
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].id").isNumber())
                .andExpect(jsonPath("$[0].title").value("Project Hail Mary"))
                .andExpect(jsonPath("$[1].id").isNumber())
                .andExpect(jsonPath("$[1].title").value("Scream 7"))
                .andExpect(status().isCreated());

        verify(movieSyncService, times(1)).syncTrendingMoviesFromTrakt();
    }

    @Test
    void updateMoviesWithTrailers_updatesMoviesWithTrailers()  throws Exception {
        YouTubeSyncSummary youTubeSyncSummary = YouTubeSyncSummary.builder()
                .moviesScanned(10)
                .trailersUpdated(6)
                .trailersNotFound(4)
                .failures(0)
                .build();

        when(movieSyncService.syncYouTubeTrailersFromMdbList()).thenReturn(youTubeSyncSummary);


        mockMvc.perform(patch("/api/v1/admin/movie/update-youtube-trailers")
                .with(user("admin").roles("ADMIN"))
                .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.moviesScanned").value(10))
                .andExpect(jsonPath("$.trailersUpdated").value(6))
                .andExpect(jsonPath("$.trailersNotFound").value(4))
                .andExpect(jsonPath("$.failures").value(0));

        verify(movieSyncService, times(1)).syncYouTubeTrailersFromMdbList();
    }

    @Test
    void updateMoviesMissingRuntime_returnsUpdatedRuntimeSummary() throws Exception {
        MovieRuntimeUpdateSummary runtimeUpdateSummary = new MovieRuntimeUpdateSummary(27, 19);

        when(movieSyncService.updateMovieRuntime()).thenReturn(runtimeUpdateSummary);

        mockMvc.perform(patch("/api/v1/admin/movie/update-runtime")
                .with(user("admin").roles("ADMIN"))
                .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.moviesMissingRuntime").value(27))
                .andExpect(jsonPath("$.moviesUpdatedWithRuntime").value(19));

        verify(movieSyncService, times(1)).updateMovieRuntime();
    }

    @Test
    void updateMovieRating_returnsNoContent() throws Exception {
        mockMvc.perform(patch("/api/v1/admin/movie/update-rating")
                .with(user("admin").roles("ADMIN"))
                .with(csrf()))
                .andExpect(status().isNoContent());

        verify(movieSyncService).updateMoviesMissingRating();
    }

    @Test
    void updateDigitalReleaseDateFromMdbList_returnsSummary() throws Exception {
        DigitalReleaseSummary summary = new DigitalReleaseSummary(5, 2, List.of(1L, 2L), 2, List.of(3L, 4L), 1 );

        when(movieSyncService.updateDigitalRelease()).thenReturn(summary);

        mockMvc.perform(patch("/api/v1/admin/movie/update-digital-release-date")
                .with(user("admin").roles("ADMIN"))
                .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.moviesScanned").value(5))
                .andExpect(jsonPath("$.releaseDateFound").value(2))
                .andExpect(jsonPath("$.foundMovieIds").isArray())
                .andExpect(jsonPath("$.releaseDateNotFound").value(2))
                .andExpect(jsonPath("$.notFoundMovieIds").isArray())
                .andExpect(jsonPath("$.failures").value(1));

        verify(movieSyncService).updateDigitalRelease();
    }

}