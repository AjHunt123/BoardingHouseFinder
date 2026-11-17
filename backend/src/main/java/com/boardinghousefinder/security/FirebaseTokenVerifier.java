package com.boardinghousefinder.security;

import com.boardinghousefinder.model.Role;
import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseToken;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Verifies the signature, expiry and audience of a Firebase ID token locally (no database read).
 * Known limit: a suspended user keeps access until the token expires (up to 1 hour). Phase 4 adds
 * token revocation when an administrator suspends an account.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FirebaseTokenVerifier implements TokenVerifier {

    private final FirebaseApp firebaseApp;

    @Override
    public Optional<AuthenticatedUser> verify(String idToken) {
        try {
            FirebaseToken token = FirebaseAuth.getInstance(firebaseApp).verifyIdToken(idToken);
            return Optional.of(new AuthenticatedUser(token.getUid(), token.getEmail(), parseRole(token.getClaims().get("role"))));
        } catch (FirebaseAuthException | IllegalArgumentException e) {
            log.debug("Rejected token: {}", e.getMessage());
            return Optional.empty();
        }
    }

    private Role parseRole(Object claim) {
        if (claim == null) {
            return null;
        }
        try {
            return Role.valueOf(claim.toString());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
