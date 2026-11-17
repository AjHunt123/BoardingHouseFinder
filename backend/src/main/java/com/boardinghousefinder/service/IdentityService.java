package com.boardinghousefinder.service;

import com.boardinghousefinder.model.Role;

import java.util.Optional;

/** Creates and looks up login accounts (implemented with Firebase Authentication). */
public interface IdentityService {

    /** Creates a login account, gives it the role, and returns its uid. Throws ConflictException if the email is taken. */
    String createUser(String email, String password, String displayName, Role role);

    Optional<String> findUidByEmail(String email);

    void deleteUser(String uid);
}
