package com.boardinghousefinder.controller;

import com.boardinghousefinder.seed.DemoAccounts;
import org.springframework.context.annotation.Profile;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * DEVELOPMENT ONLY. The list behind the demo login selector on the web login page (and the Android
 * development documentation). Selecting an account only fills in the form: the user still clicks Login.
 * This controller does not exist in production.
 */
@Profile("dev")
@RestController
@RequestMapping(value = "/api/dev", produces = MediaType.APPLICATION_JSON_VALUE)
public class DevDemoController {

    public record DemoAccountResponse(String label, String email, String password, String role) {
    }

    @GetMapping("/demo-accounts")
    public List<DemoAccountResponse> demoAccounts() {
        return DemoAccounts.ALL.stream()
                .map(a -> new DemoAccountResponse(a.label(), a.email(), DemoAccounts.PASSWORD, a.role().name()))
                .toList();
    }
}
