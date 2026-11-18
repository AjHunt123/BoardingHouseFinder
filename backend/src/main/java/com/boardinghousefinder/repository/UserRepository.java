package com.boardinghousefinder.repository;

import com.boardinghousefinder.model.AccountStatus;
import com.boardinghousefinder.model.UserAccount;

import java.util.List;
import java.util.Optional;

/** Storage of user profiles. Services depend on this interface, not on Firestore. */
public interface UserRepository {

    Optional<UserAccount> findById(String uid);

    /** Creates the profile, or replaces it if it already exists. */
    void save(UserAccount account);

    /** Up to `limit` users, in no particular order. */
    List<UserAccount> findAll(int limit);

    List<UserAccount> findByAccountStatuses(List<AccountStatus> statuses);
}
