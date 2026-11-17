package com.boardinghousefinder.controller;

import com.boardinghousefinder.dto.DevLoginRequest;
import com.boardinghousefinder.dto.DevLoginResponse;
import com.boardinghousefinder.security.DevPasswordLogin;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** DEVELOPMENT ONLY: get a login token without an app. Does not exist in production. */
@Profile("dev")
@RestController
@RequestMapping(value = "/api/dev", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
public class DevAuthController {

    private final DevPasswordLogin devPasswordLogin;

    @PostMapping(value = "/login", consumes = MediaType.APPLICATION_JSON_VALUE)
    public DevLoginResponse login(@Valid @RequestBody DevLoginRequest request) {
        return devPasswordLogin.login(request.email(), request.password());
    }
}
