package com.example.movieapi.controller;

import com.example.movieapi.dto.CollectionView;
import com.example.movieapi.dto.NewCollectionDto;
import com.example.movieapi.entity.CollectionType;
import com.example.movieapi.entity.MovieCollection;
import com.example.movieapi.model.CurrentUserId;
import com.example.movieapi.service.MovieCollectionService;
import com.example.movieapi.service.MovieViewAssemblerService;
import io.github.wimdeblauwe.htmx.spring.boot.mvc.HxRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;


@Controller
@RequestMapping("/collections")
@RequiredArgsConstructor
public class CollectionsController {

    private final MovieCollectionService collectionService;
    private final MovieViewAssemblerService movieViewAssemblerService;
    private static final String COLLECTION_DTO = "newCollectionDto";

    @GetMapping
    public String showAllCollections(@CurrentUserId Long userId, Model model) {
        CollectionView collectionView = movieViewAssemblerService.buildAllCollectionView(userId, 0);
        model.addAttribute("collectionView", collectionView);
        return "all-collections";
    }

    @HxRequest
    @GetMapping("/nextPage")
    public String collectionsNextPage(@RequestParam(name = "page", defaultValue = "1") int page,
                                      @CurrentUserId Long userId,
                                      Model model) {
        CollectionView collectionView = movieViewAssemblerService.buildAllCollectionView(userId, page);
        model.addAttribute("collectionView", collectionView);
        return "fragments/page :: collectionPage";
    }

    // HTMX endpoint: Returns just the form fragment
    @HxRequest
    @GetMapping("/add-form")
    public String showAddForm(Model model) {
        model.addAttribute(COLLECTION_DTO, new NewCollectionDto());
        return "fragments/collection-form :: add-form";
    }

    // HTMX endpoint: Removes the form (cancel button)
    @HxRequest
    @GetMapping("/cancel-form")
    public String cancelForm() {
        return "fragments/collection-form :: empty";
    }

    @HxRequest
    @PostMapping("/add")
    public String addCollection(@Valid @ModelAttribute("newCollectionDto") NewCollectionDto newCollectionDto,
                                BindingResult bindingResult,
                                @CurrentUserId Long userId,
                                Model model) {

        if (bindingResult.hasErrors()) {
            // Returning the form with errors
            model.addAttribute(COLLECTION_DTO, newCollectionDto);
            return "fragments/collection-form :: collection-add-form";
        }

        if (collectionService.nameExists(newCollectionDto.getName(), userId)) {
            bindingResult.rejectValue("name", "name.duplicate", "This collection name already exists");
            model.addAttribute(COLLECTION_DTO, newCollectionDto);
            return "fragments/collection-form :: collection-add-form";
        }

        MovieCollection collection = collectionService.createUserCollection(userId, newCollectionDto.getName(), CollectionType.CUSTOM);

        model.addAttribute("collection", collection);

        return "redirect:htmx:/collections";
    }
}
