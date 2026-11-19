package com.boardinghousefinder.service.impl;

import com.boardinghousefinder.exception.ConflictException;
import com.boardinghousefinder.model.Role;
import com.boardinghousefinder.service.IdentityService;
import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.AuthErrorCode;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.UserRecord;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class FirebaseIdentityService implements IdentityService {

    private final FirebaseApp firebaseApp;

    private FirebaseAuth auth() {
        return FirebaseAuth.getInstance(firebaseApp);
    }

    @Override
    public String createUser(String uid, String email, String password, String displayName, Role role) {
        UserRecord.CreateRequest request = new UserRecord.CreateRequest()
                .setEmail(email)
                .setPassword(password)
                .setDisplayName(displayName);
        if (uid != null) {
            request.setUid(uid);
        }
        UserRecord record;
        try {
            record = auth().createUser(request);
        } catch (FirebaseAuthException e) {
            if (e.getAuthErrorCode() == AuthErrorCode.EMAIL_ALREADY_EXISTS
                    || e.getAuthErrorCode() == AuthErrorCode.UID_ALREADY_EXISTS) {
                throw new ConflictException("An account with this email already exists.");
            }
            throw new IllegalStateException("Could not create the login account.", e);
        }
        try {
            // The role lives in a Firebase "custom claim": only this backend can set it,
            // and it is signed into every login token, so users cannot give themselves a role.
            auth().setCustomUserClaims(record.getUid(), Map.of("role", role.name()));
        } catch (FirebaseAuthException e) {
            deleteUser(record.getUid());
            throw new IllegalStateException("Could not assign the role.", e);
        }
        return record.getUid();
    }

    @Override
    public void ensureRole(String uid, Role role) {
        try {
            auth().setCustomUserClaims(uid, Map.of("role", role.name()));
        } catch (FirebaseAuthException e) {
            throw new IllegalStateException("Could not assign the role.", e);
        }
    }

    @Override
    public Optional<String> findUidByEmail(String email) {
        try {
            return Optional.of(auth().getUserByEmail(email).getUid());
        } catch (FirebaseAuthException e) {
            if (e.getAuthErrorCode() == AuthErrorCode.USER_NOT_FOUND) {
                return Optional.empty();
            }
            throw new IllegalStateException("Could not look up the account.", e);
        }
    }

    @Override
    public void setDisabled(String uid, boolean disabled) {
        try {
            auth().updateUser(new UserRecord.UpdateRequest(uid).setDisabled(disabled));
        } catch (FirebaseAuthException e) {
            throw new IllegalStateException("Could not change the login account status.", e);
        }
    }

    @Override
    public void revokeTokens(String uid) {
        try {
            auth().revokeRefreshTokens(uid);
        } catch (FirebaseAuthException e) {
            throw new IllegalStateException("Could not revoke the login tokens.", e);
        }
    }

    @Override
    public void deleteUser(String uid) {
        try {
            auth().deleteUser(uid);
        } catch (FirebaseAuthException e) {
            log.warn("Could not delete login account {}", uid, e);
        }
    }
}
