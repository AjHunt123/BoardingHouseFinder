package com.boardinghousefinder.controller;

import com.boardinghousefinder.seed.DemoDataService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** DEVELOPMENT ONLY and administrators only: put the demo data back to its starting state before a demonstration. */
@Profile("dev")
@RestController
@RequestMapping(value = "/api/admin/dev", produces = MediaType.APPLICATION_JSON_VALUE)
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminDemoController {

    private final DemoDataService demoDataService;

    /** Deletes the demo accounts and everything they own (not other data), then creates them again. Takes a minute. */
    @PostMapping("/reset-demo")
    public DemoDataService.Summary resetDemo() {
        return demoDataService.reset();
    }
}
