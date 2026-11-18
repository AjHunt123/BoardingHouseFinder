package com.boardinghousefinder.security;

import com.boardinghousefinder.model.AccountStatus;
import com.boardinghousefinder.model.UserAccount;
import com.boardinghousefinder.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

/** After a restart, remembers which accounts are suspended or deactivated. */
@Slf4j
@Component
@RequiredArgsConstructor
public class BlockedAccountsLoader implements CommandLineRunner {

    private final UserRepository userRepository;
    private final BlockedAccounts blockedAccounts;

    @Override
    public void run(String... args) {
        try {
            List<String> uids = userRepository
                    .findByAccountStatuses(List.of(AccountStatus.SUSPENDED, AccountStatus.DEACTIVATED))
                    .stream().map(UserAccount::getUid).toList();
            blockedAccounts.blockAll(uids);
            log.info("Loaded {} blocked account(s).", uids.size());
        } catch (RuntimeException e) {
            log.warn("Could not load blocked accounts: {}", e.getMessage());
        }
    }
}
