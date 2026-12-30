package com.example.movieapi.controller;

import com.example.movieapi.dto.ChangePasswordDto;
import com.example.movieapi.dto.RedirectInfo;
import com.example.movieapi.dto.UserPasswordDto;
import com.example.movieapi.entity.AppUser;
import com.example.movieapi.entity.Provider;
import com.example.movieapi.exception.GoogleTokenRevocationFailedException;
import com.example.movieapi.model.AppUserPrincipal;
import com.example.movieapi.model.AuthenticatedUser;
import com.example.movieapi.model.CurrentUserId;
import com.example.movieapi.service.AccountDeletionService;
import com.example.movieapi.service.validator.ChangePasswordValidator;
import com.example.movieapi.service.MovieCollectionService;
import com.example.movieapi.service.UserService;
import com.example.movieapi.utility.FormatUtil;
import io.github.wimdeblauwe.htmx.spring.boot.mvc.HxRequest;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;


@Slf4j
@Controller
@RequestMapping("/user")
public class UserProfileController {

    private final MovieCollectionService collectionService;
    private final ChangePasswordValidator changePasswordValidator;
    private final UserService userService;
    private final AccountDeletionService accountDeletionService;

    @Autowired
    public UserProfileController(MovieCollectionService collectionService, ChangePasswordValidator changePasswordValidator, UserService userService, AccountDeletionService accountDeletionService) {
        this.collectionService = collectionService;
        this.changePasswordValidator = changePasswordValidator;
        this.userService = userService;
        this.accountDeletionService = accountDeletionService;
    }

    @ModelAttribute
    public void addUserData(@CurrentUserId Long userId, Model model) {
        AppUser user = userService.loadByUserId(userId);
        if (user != null) {
            int collectionCount = collectionService.getCollectionCount(user);
            String memberSince = FormatUtil.formatUserRegisterDate(user.getCreatedAt());
            String username = user.getUsername();
            model.addAttribute("collectionCount", collectionCount);
            model.addAttribute("memberSince", memberSince);
            model.addAttribute("username", username);
        }
    }

    @GetMapping("/profile")
    public String showProfilePage() {
        return "profile-settings";
    }

    @HxRequest
    @GetMapping("/dashboard")
    public String userDashBoard() {
        return "fragments/profile :: dashboard";
    }

    @HxRequest
    @GetMapping("/account/settings")
    public String showAccountSettingsPage(@ModelAttribute("changePasswordDto") ChangePasswordDto changePasswordDto,
                                          @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
                                          Model model) {
        AppUser user = authenticatedUser.getUser();
        if (user.getPassword() == null || user.getPassword().isEmpty()) {
            return "fragments/setup-password :: set-password";
        }
        return "fragments/change-password :: password-change";
    }

    @HxRequest
    @PostMapping("/account/settings/process-change-password")
    public String changePassword(@Valid @ModelAttribute("changePasswordDto") ChangePasswordDto changePasswordDto,
                                 BindingResult result,
                                 @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
                                 RedirectAttributes redirectAttributes,
                                 HttpServletRequest request) {

        // Validating the submitted changePasswordDto
        changePasswordValidator.validate(changePasswordDto, result);

        if (result.hasErrors()) {
            return "fragments/change-password :: password-change";
        }

        // Changing the password and saving the user
        userService.changePassword(authenticatedUser, changePasswordDto.getNewPassword());

        // Invalidate the current session and log the current user out
        userService.performLogout(request);

        redirectAttributes.addFlashAttribute("passwordChangeSuccess", true);

        return "redirect:htmx:/auth/login";
    }

    @GetMapping("/delete-modal")
    public String showDeleteModal() {
        return "fragments/modal :: delete-confirmation-prompt";
    }

    @GetMapping("/proceed-account-deletion")
    public String proceedAccountDeletion(@AuthenticationPrincipal AppUserPrincipal principal, @ModelAttribute("userPasswordDto") UserPasswordDto dto) {
        AppUser user = userService.loadByUserId(principal.getUserId());

        if (user.getProvider() == Provider.LOCAL) {
            return "fragments/modal :: confirm-with-password";
        } else {
            return "fragments/modal :: delete-google-confirmation";
        }
    }

    @PostMapping("/delete-account")
    public String deleteAccount(@AuthenticationPrincipal AppUserPrincipal principal,
                                 HttpServletRequest request,
                                 RedirectAttributes redirectAttributes, @ModelAttribute("userPasswordDto") UserPasswordDto dto, BindingResult result) {

        AppUser user = userService.loadByUserId(principal.getUserId());

        if (user.getProvider() == Provider.LOCAL && (result.hasErrors() || !userService.isValidPassword(user, dto.currentPassword()))) {
                result.rejectValue("currentPassword", "password.incorrect", "Current password is incorrect");
                return "fragments/modal :: confirm-with-password";
        }

        // Initiate account deletion
        try {
            accountDeletionService.deleteUserAccount(principal.getUserId());
        } catch (GoogleTokenRevocationFailedException e) {
            log.warn("Google authorization revocation failed.", e);
            return "fragments/modal :: google-deletion-error";
        }


        // Invalidate the current session after account deletion
        userService.performLogout(request);

        RedirectInfo redirectInfo = new RedirectInfo("Success", "Your account has been deleted as per your request.");
        redirectAttributes.addFlashAttribute("redirectInfo", redirectInfo);

        return "redirect:htmx:/auth/login";
    }
}
