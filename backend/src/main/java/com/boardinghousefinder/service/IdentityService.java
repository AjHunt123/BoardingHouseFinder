package com.boardinghousefinder.service;

import com.boardinghousefinder.model.Role;

import java.util.Optional;

/** Creates and looks up login accounts (implemented with Firebase Authentication). */
public interface IdentityService {

    /** Creates a login account, gives it the role, and returns its uid. Throws ConflictException if the email is taken. */
    default String createUser(String email, String password, String displayName, Role role) {
        return createUser(null, email, password, displayName, role);
    }

    /** Same, but with a fixed uid (used for demo accounts so their ids are predictable). uid may be null. */
    String createUser(String uid, String email, String password, String displayName, Role role);

    Optional<String> findUidByEmail(String email);

    /** Makes sure the account carries the given role claim (idempotent; fixes accounts created by hand). */
    void ensureRole(String uid, Role role);

    void deleteUser(String uid);

    /** A disabled account cannot sign in again. */
    void setDisabled(String uid, boolean disabled);

    /** Invalidates the refresh tokens so the user cannot get new login tokens. */
    void revokeTokens(String uid);
}
