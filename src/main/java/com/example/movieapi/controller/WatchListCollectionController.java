package com.example.movieapi.controller;

import com.example.movieapi.model.CurrentUserId;
import com.example.movieapi.service.MovieCollectionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/user")
public class WatchListCollectionController {

    private final MovieCollectionService movieCollectionService;

    @Autowired
    public WatchListCollectionController(MovieCollectionService movieCollectionService) {
        this.movieCollectionService = movieCollectionService;
    }

    @PostMapping("/collections/watchlist/toggle")
    public String watchListToggle(@RequestParam Long movieId,
                                  @CurrentUserId Long userId,
                                  Model model) {
        boolean isWatchListed = movieCollectionService.toggleWatchListed(userId, movieId);

        model.addAttribute("movieId", movieId);
        model.addAttribute("isWatchListed", isWatchListed);
        return "fragments/buttons :: watch-list-button";
    }
}
