package com.boardinghousefinder.service.impl;

import com.boardinghousefinder.dto.AdminUserResponse;
import com.boardinghousefinder.exception.ConflictException;
import com.boardinghousefinder.exception.ForbiddenActionException;
import com.boardinghousefinder.exception.NotFoundException;
import com.boardinghousefinder.model.AccountStatus;
import com.boardinghousefinder.model.Role;
import com.boardinghousefinder.model.UserAccount;
import com.boardinghousefinder.repository.UserRepository;
import com.boardinghousefinder.security.BlockedAccounts;
import com.boardinghousefinder.service.AccountAdminService;
import com.boardinghousefinder.service.IdentityService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AccountAdminServiceImpl implements AccountAdminService {

    private static final int MAX_USERS = 500;

    private final UserRepository userRepository;
    private final IdentityService identityService;
    private final BlockedAccounts blockedAccounts;

    @Override
    public List<AdminUserResponse> list(Role role, AccountStatus status, String query) {
        String needle = query == null || query.isBlank() ? null : query.trim().toLowerCase(Locale.ROOT);
        return userRepository.findAll(MAX_USERS).stream()
                .filter(u -> role == null || u.getRole() == role)
                .filter(u -> status == null || u.getAccountStatus() == status)
                .filter(u -> needle == null
                        || (u.getEmail() != null && u.getEmail().toLowerCase(Locale.ROOT).contains(needle))
                        || (u.getFullName() != null && u.getFullName().toLowerCase(Locale.ROOT).contains(needle)))
                .sorted(Comparator.comparing(UserAccount::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .map(this::toResponse)
                .toList();
    }

    @Override
    public AdminUserResponse get(String uid) {
        return toResponse(find(uid));
    }

    @Override
    public AdminUserResponse suspend(String adminUid, String uid, String reason) {
        return block(adminUid, uid, AccountStatus.SUSPENDED, reason);
    }

    @Override
    public AdminUserResponse deactivate(String adminUid, String uid, String reason) {
        return block(adminUid, uid, AccountStatus.DEACTIVATED, reason);
    }

    @Override
    public AdminUserResponse reactivate(String uid) {
        UserAccount user = find(uid);
        if (user.getAccountStatus() == AccountStatus.ACTIVE) {
            throw new ConflictException("This account is already active.");
        }
        user.setAccountStatus(AccountStatus.ACTIVE);
        user.setStatusNote(null);
        user.setUpdatedAt(Instant.now());
        userRepository.save(user);
        blockedAccounts.unblock(uid);
        identityService.setDisabled(uid, false);
        return toResponse(user);
    }

    /**
     * Order matters: first block in memory (instant effect even if something below fails), then save the
     * status, then disable the Firebase login and revoke its refresh tokens (so no new tokens can be issued).
     */
    private AdminUserResponse block(String adminUid, String uid, AccountStatus newStatus, String reason) {
        UserAccount user = find(uid);
        if (user.getRole() == Role.ADMIN || uid.equals(adminUid)) {
            throw new ForbiddenActionException("Administrator accounts cannot be suspended or deactivated here.");
        }
        if (user.getAccountStatus() == newStatus) {
            throw new ConflictException("This account is already " + newStatus.name().toLowerCase(Locale.ROOT) + ".");
        }
        blockedAccounts.block(uid);
        user.setAccountStatus(newStatus);
        user.setStatusNote(reason.trim());
        user.setUpdatedAt(Instant.now());
        userRepository.save(user);
        identityService.setDisabled(uid, true);
        identityService.revokeTokens(uid);
        return toResponse(user);
    }

    private UserAccount find(String uid) {
        return userRepository.findById(uid).orElseThrow(() -> new NotFoundException("User not found."));
    }

    private AdminUserResponse toResponse(UserAccount u) {
        return new AdminUserResponse(u.getUid(), u.getEmail(), u.getFullName(), u.getContactNumber(), u.getRole(),
                u.getAccountStatus(), u.getStatusNote(), u.getLandlordVerificationStatus(), u.getCreatedAt());
    }
}
