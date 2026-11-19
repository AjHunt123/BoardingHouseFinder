package com.boardinghousefinder.seed;

import com.boardinghousefinder.model.AccountStatus;
import com.boardinghousefinder.model.Role;
import com.boardinghousefinder.model.UserAccount;
import com.boardinghousefinder.repository.UserRepository;
import com.boardinghousefinder.service.IdentityService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * DEVELOPMENT ONLY. Makes sure the DEMO administrator exists so role-based access can be tested.
 * Safe to run on every start: it does nothing if the account already exists.
 * Phase 5 replaces this with the full demo data seeder.
 */
@Slf4j
@Component
@Order(2)
@Profile("dev")
@RequiredArgsConstructor
public class DevAdminSeeder implements CommandLineRunner {

    static final String ADMIN_EMAIL = "admin@boardinghouse.com";
    static final String DEMO_PASSWORD = "Demo123!";

    private final IdentityService identityService;
    private final UserRepository userRepository;

    @Override
    public void run(String... args) {
        try {
            String uid = identityService.findUidByEmail(ADMIN_EMAIL)
                    .orElseGet(() -> identityService.createUser(
                            ADMIN_EMAIL, DEMO_PASSWORD, "System Administrator (DEMO)", Role.ADMIN));
            identityService.ensureRole(uid, Role.ADMIN);
            if (userRepository.findById(uid).isEmpty()) {
                Instant now = Instant.now();
                userRepository.save(UserAccount.builder()
                        .uid(uid).email(ADMIN_EMAIL).fullName("System Administrator (DEMO)")
                        .role(Role.ADMIN).accountStatus(AccountStatus.ACTIVE)
                        .createdAt(now).updatedAt(now).build());
            }
            log.info("DEMO administrator ready: {} (password {})", ADMIN_EMAIL, DEMO_PASSWORD);
        } catch (RuntimeException e) {
            log.warn("Could not prepare the DEMO administrator: {}", e.getMessage());
        }
    }
}
