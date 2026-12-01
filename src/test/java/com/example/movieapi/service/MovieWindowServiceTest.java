package com.example.movieapi.service;

import com.example.movieapi.dto.MovieDto;
import com.example.movieapi.dto.MovieViewDto;
import com.example.movieapi.dto.MovieWindowView;
import com.example.movieapi.entity.AppUser;
import com.example.movieapi.entity.CollectionType;
import com.example.movieapi.pagination.MovieCursorCodec;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.KeysetScrollPosition;
import org.springframework.data.domain.ScrollPosition;
import org.springframework.data.domain.Window;
import java.util.List;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MovieWindowServiceTest {

    @Mock
    MovieViewAssemblerService viewAssemblerService;

    @Mock
    MovieCollectionService collectionService;

    @Mock
    MovieCursorCodec cursorCodec;

    @Mock
    Window<MovieDto> moviesWindow;

    @InjectMocks
    MovieWindowService movieWindowService;

    @Test
    void prepareViewUsesInitialKeysetPositionWhenCursorIsNull() {
        AppUser user = new AppUser();

        MovieDto movieDtoOne = MovieDto.builder().id(101L).title("Resident Evil").build();
        MovieDto movieDtoTwo = MovieDto.builder().id(102L).title("Bladerunner 2099").build();

        List<MovieDto> movies = List.of(movieDtoOne, movieDtoTwo);

        when(moviesWindow.getContent()).thenReturn(movies);
        when(moviesWindow.hasNext()).thenReturn(false);

        when(collectionService.getMoviesByCollectionType(
                eq(CollectionType.NOW_PLAYING),
                any(ScrollPosition.class),
                eq(20)
        )).thenReturn(moviesWindow);

        MovieViewDto viewDtoOne = MovieViewDto.builder()
                .movieDto(movieDtoOne)
                .isFavorited(false)
                .isInWatchList(false)
                .isWatched(false)
                .isSubscribable(false)
                .isSubscribed(false)
                .build();

        MovieViewDto viewDtoTwo = MovieViewDto.builder()
                .movieDto(movieDtoTwo)
                .isFavorited(false)
                .isInWatchList(false)
                .isWatched(false)
                .isSubscribable(false)
                .isSubscribed(false)
                .build();

        List<MovieViewDto> viewDtos = List.of(viewDtoOne, viewDtoTwo);

        when(viewAssemblerService.buildMovieView(user, movies)).thenReturn(viewDtos);

        MovieWindowView windowView = movieWindowService.prepareView(user, CollectionType.NOW_PLAYING, null);

        assertThat(windowView).isNotNull();
        assertThat(windowView.movies()).containsExactlyElementsOf(viewDtos);
        assertThat(windowView.hasNext()).isFalse();
        assertThat(windowView.nextCursor()).isNull();

        ArgumentCaptor<ScrollPosition> positionArgumentCaptor = ArgumentCaptor.forClass(ScrollPosition.class);

        verify(collectionService).getMoviesByCollectionType(eq(CollectionType.NOW_PLAYING), positionArgumentCaptor.capture(), eq(20));

        KeysetScrollPosition scrollPosition = (KeysetScrollPosition) positionArgumentCaptor.getValue();

        assertThat(scrollPosition.isInitial()).isTrue();

        verifyNoInteractions(cursorCodec);
    }
}