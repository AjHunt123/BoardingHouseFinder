package com.boardinghousefinder.repository;

import com.boardinghousefinder.model.UserAccount;

import java.util.Optional;

/** Storage of user profiles. Services depend on this interface, not on Firestore. */
public interface UserRepository {

    Optional<UserAccount> findById(String uid);

    /** Creates the profile, or replaces it if it already exists. */
    void save(UserAccount account);
}
