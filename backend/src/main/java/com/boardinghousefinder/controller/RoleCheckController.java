package com.boardinghousefinder.controller;

import com.boardinghousefinder.security.AuthenticatedUser;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** Temporary endpoints to prove role-based access works. Removed once real features exist. */
@RestController
@RequestMapping(value = "/api/role-check", produces = MediaType.APPLICATION_JSON_VALUE)
public class RoleCheckController {

    @GetMapping("/student")
    @PreAuthorize("hasRole('STUDENT')")
    public Map<String, String> student(@AuthenticationPrincipal AuthenticatedUser user) {
        return reply("student", user);
    }

    @GetMapping("/landlord")
    @PreAuthorize("hasRole('LANDLORD')")
    public Map<String, String> landlord(@AuthenticationPrincipal AuthenticatedUser user) {
        return reply("landlord", user);
    }

    @GetMapping("/admin")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, String> admin(@AuthenticationPrincipal AuthenticatedUser user) {
        return reply("administrator", user);
    }

    private Map<String, String> reply(String area, AuthenticatedUser user) {
        return Map.of("message", "Welcome to the " + area + " area.",
                "uid", user.uid(), "role", String.valueOf(user.role()));
    }
}
