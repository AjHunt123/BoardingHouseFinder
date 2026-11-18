package com.boardinghousefinder.seed;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/** DEVELOPMENT ONLY. Creates the demo data on startup if it is not there yet (safe to run on every start). */
@Slf4j
@Component
@Order(3)
@Profile("dev")
@RequiredArgsConstructor
public class DemoDataSeeder implements CommandLineRunner {

    private final DemoDataService demoDataService;

    @Override
    public void run(String... args) {
        try {
            demoDataService.seedIfMissing();
        } catch (RuntimeException e) {
            log.warn("Could not create the demo data: {}", e.getMessage(), e);
        }
    }
}
