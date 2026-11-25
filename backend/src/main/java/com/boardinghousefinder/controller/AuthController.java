package com.boardinghousefinder.controller;

import com.boardinghousefinder.dto.RegisterRequest;
import com.boardinghousefinder.dto.UserResponse;
import com.boardinghousefinder.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(value = "/api/auth", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;

    /**
     * POST /api/auth/register (public). Creates a STUDENT or LANDLORD account. Administrators
     * cannot be registered here. After this, the app signs in with the Firebase SDK.
     */
    @PostMapping(value = "/register", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse register(@Valid @RequestBody RegisterRequest request) {
        return userService.register(request);
    }

    /**
     * POST /api/auth/google/complete (signed in). Called once after the first Google sign-in, when the person
     * chooses STUDENT or LANDLORD. Afterwards the app refreshes its token to receive the role.
     */
    @PostMapping(value = "/google/complete", consumes = MediaType.APPLICATION_JSON_VALUE)
    public UserResponse completeGoogle(
            @org.springframework.security.core.annotation.AuthenticationPrincipal com.boardinghousefinder.security.AuthenticatedUser user,
            @Valid @RequestBody com.boardinghousefinder.dto.GoogleCompleteRequest request) {
        return userService.completeGoogleSignIn(user, request);
    }
}
