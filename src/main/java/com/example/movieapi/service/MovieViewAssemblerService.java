package com.example.movieapi.service;

import com.example.movieapi.dto.*;
import com.example.movieapi.entity.AppUser;
import com.example.movieapi.entity.MovieCollection;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;

@Service
public class MovieViewAssemblerService {

    private final MovieCollectionService collectionService;
    private final MovieSubscriptionService subscriptionService;
    private final WatchedMovieService watchedMovieService;

    @Autowired
    public MovieViewAssemblerService(MovieCollectionService collectionService, MovieSubscriptionService subscriptionService, WatchedMovieService watchedMovieService) {
        this.collectionService = collectionService;
        this.subscriptionService = subscriptionService;
        this.watchedMovieService = watchedMovieService;
    }

    public List<MovieViewDto> buildMovieView(Long userId, List<MovieDto> dtoList) {
        Set<Long> favoritedMovieIds = Set.of();
        Set<Long> subscribedMovieIds = Set.of();
        Set<Long> watchListedMovieIds = Set.of();
        Set<Long> watchedMovieIds = Set.of();

        if (userId != null) {
            favoritedMovieIds = collectionService.getFavoritedMovieIds(userId);
            subscribedMovieIds = subscriptionService.getSubscribedMovieIds(userId);
            watchListedMovieIds = collectionService.getWatchListedMovieIds(userId);
            watchedMovieIds = watchedMovieService.getWatchedMoviesIds(userId);
        }

        Set<Long> finalFavoritedMovieIds = favoritedMovieIds;
        Set<Long> finalSubscribedMovieIds = subscribedMovieIds;
        Set<Long> finalWatchListedMovieIds = watchListedMovieIds;
        Set<Long> finalWatchedMovieIds = watchedMovieIds;

        return dtoList.stream()
                .map(movieDto -> buildMovieViewDto(movieDto,
                        finalFavoritedMovieIds,
                        finalSubscribedMovieIds,
                        finalWatchListedMovieIds,
                        finalWatchedMovieIds))
                .toList();

    }

    private MovieViewDto buildMovieViewDto(MovieDto movieDto,
                                           Set<Long> favoriteMovieIds,
                                           Set<Long> subscribedMovieIds,
                                           Set<Long> watchListedMovieIds,
                                           Set<Long> watchedMovieIds) {
        return MovieViewDto.builder()
                .movieDto(movieDto)
                .isFavorited(favoriteMovieIds.contains(movieDto.id()))
                .isInWatchList(watchListedMovieIds.contains(movieDto.id()))
                .isSubscribed(subscribedMovieIds.contains(movieDto.id()))
                .isSubscribable(MoviePolicyService.isMovieSubscribable(movieDto.releaseDate(), movieDto.usDigitalReleaseDate()))
                .isWatched(watchedMovieIds.contains(movieDto.id()))
                .build();
    }

    // TODO: Refactor this or make a collection view builder service
    public CollectionView buildAllCollectionView(Long userId, int pageNumber) {
        Pageable pageable = PageRequest.of(pageNumber, 10);
        Page<MovieCollection> movieCollectionsPage = collectionService.getAllUserCollections(userId, pageable);

        if (movieCollectionsPage.hasContent()) {
            List<MovieCollection> movieCollections = movieCollectionsPage.getContent();

            var sorted = collectionService.sortByCollectionTypeAndThenByUpdatedAt(movieCollections);

            List<CollectionDto> collectionDtos = sorted.stream()
                    .map(this::toCollectionDto)
                    .toList();

            return new CollectionView(collectionDtos, movieCollectionsPage.hasNext(), movieCollectionsPage.getNumber() + 1);
        }

        return new CollectionView(List.of(), movieCollectionsPage.hasNext(), movieCollectionsPage.getNumber());
    }

    public List<MovieCollectionView> buildMovieCollectionView(Long userId, Long movieId) {
        // First we get all the collections for a given user
        List<MovieCollection> movieCollections = collectionService.getAllUserCollection(userId);

        return movieCollections.stream()
                .map(collection -> new MovieCollectionView(
                        collection.getName(),
                        collection.getId(),
                        collection.containsMovieWithId(movieId))
                )
                .toList();
    }


    public MoviesInCollectionView buildMoviesInCollectionView(Long collectionId, AppUser owner, int pageNumber, int pageSize) {
        Slice<MovieDto> moviesPage = collectionService.getMoviesFromCollection(collectionId, pageNumber, pageSize, owner);

        MovieCollection collection = collectionService.getCollectionByIdAndOwner(collectionId, owner);

        return MoviesInCollectionView.builder()
                .collection(toCollectionDto(collection))
                .movies(moviesPage.getContent())
                .currentPage(moviesPage.getNumber())
                .hasNext(moviesPage.hasNext())
                .build();
    }

    private CollectionDto toCollectionDto(MovieCollection collection) {
        return CollectionDto.builder()
                .name(collection.getName())
                .id(collection.getId())
                .type(collection.getType())
                .formattedSize(collection.formattedCollectionSize())
                .build();
    }
}
