package com.example.movieapi.controller;

import com.example.movieapi.dto.ChangeWatchedAtDateDto;
import com.example.movieapi.dto.WatchedMovieDto;
import com.example.movieapi.model.CurrentUserId;
import com.example.movieapi.service.WatchedMovieService;
import io.github.wimdeblauwe.htmx.spring.boot.mvc.HtmxResponse;
import io.github.wimdeblauwe.htmx.spring.boot.mvc.HxRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.view.FragmentsRendering;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/user/movies/history")
public class WatchedHistoryController {

    private final WatchedMovieService watchedMovieService;


    public WatchedHistoryController(WatchedMovieService watchedMovieService) {
        this.watchedMovieService = watchedMovieService;
    }

    @GetMapping()
    public String showWatchedMoviesHistory(@CurrentUserId Long userId, Model model) {

        Map<LocalDate, List<WatchedMovieDto>> movieHistoryMap = watchedMovieService.getWatchedMovies(userId);
        model.addAttribute("movieHistoryMap", movieHistoryMap);
        return "watched-history";
    }

    @HxRequest
    @PostMapping("/toggle")
    public FragmentsRendering toggleWatched(@RequestParam Long movieId,
                                            @CurrentUserId Long userId,
                                            Model model) {
        boolean isWatched = watchedMovieService.toggleWatched(userId, movieId);

        model.addAttribute("isWatched", isWatched);
        model.addAttribute("movieId", movieId);
        model.addAttribute("message", "Movie successfully marked as watched");

        return FragmentsRendering
                .fragment("fragments/buttons :: mark-as-watched-unwatched-button")
                .fragment("fragments/toasts :: hx-success")
                .build();
    }

    @HxRequest
    @DeleteMapping("/unwatched")
    public ResponseEntity<Void> markUnwatched(@RequestParam Long movieId,
                                              @RequestParam LocalDate date,
                                              @CurrentUserId Long userId,
                                              HtmxResponse htmxResponse) {
        watchedMovieService.markAsUnwatched(userId, movieId);

        int moviesWatchedOnDate = watchedMovieService.getWatchedMoviesCount(userId, date);
        if (moviesWatchedOnDate == 0) {
            // If there are no more movies on the given date then remove the whole container along with date that shows on page
            htmxResponse.setRetarget("closest .movies-container");
        }

        return ResponseEntity.ok().build();
    }

    @HxRequest
    @GetMapping("/edit")
    public String showDatePickerForm(@RequestParam LocalDate watchedOn, Model model) {
        ChangeWatchedAtDateDto dto = ChangeWatchedAtDateDto.builder()
                .oldWatchedDate(watchedOn)
                .build();

        model.addAttribute("changeDate", dto);
        return "fragments/forms :: changeWatchedAtDate";
    }

    @HxRequest
    @GetMapping("/edit/cancel")
    public String cancelWatchedOnDate(@RequestParam LocalDate watchedOn, Model model) {
        model.addAttribute("watchedOnDate", watchedOn);
        return "fragments/head :: watchedHistoryHeader";
    }

    @HxRequest
    @PostMapping
    public String changeWatchedOnDate(@ModelAttribute ChangeWatchedAtDateDto changeDate,
                                      @CurrentUserId Long userId,
                                      Model model) {
        if (changeDate.getOldWatchedDate().equals(changeDate.getNewWatchedDate())) {
            model.addAttribute("watchedOnDate", changeDate.getOldWatchedDate());
            return "fragments/head :: watchedHistoryHeader";
        }

        watchedMovieService.updateWatchedAt(userId, changeDate);

        model.addAttribute("watchedOnDate", changeDate.getNewWatchedDate());
        return "fragments/head :: watchedHistoryHeader";
    }
}
