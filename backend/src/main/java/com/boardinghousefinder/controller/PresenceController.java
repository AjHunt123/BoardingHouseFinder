package com.boardinghousefinder.controller;

import com.boardinghousefinder.security.AuthenticatedUser;
import com.boardinghousefinder.service.PresenceService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** The web and Android apps call these so administrators can see who is online. Any signed-in user. */
@RestController
@RequestMapping(value = "/api/presence", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
public class PresenceController {

    private final PresenceService presenceService;

    @PostMapping("/login")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void login(@org.springframework.security.core.annotation.AuthenticationPrincipal AuthenticatedUser user) {
        presenceService.login(user);
    }

    @PostMapping("/ping")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void ping(@org.springframework.security.core.annotation.AuthenticationPrincipal AuthenticatedUser user) {
        presenceService.ping(user);
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@org.springframework.security.core.annotation.AuthenticationPrincipal AuthenticatedUser user) {
        presenceService.logout(user);
    }
}
