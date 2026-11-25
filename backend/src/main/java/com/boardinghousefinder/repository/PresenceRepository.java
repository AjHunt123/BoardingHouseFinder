package com.boardinghousefinder.repository;

import com.boardinghousefinder.model.Presence;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** Storage of who is signed in. Services depend on this interface, not on Firestore. */
public interface PresenceRepository {

    Optional<Presence> findById(String uid);

    void save(Presence presence);

    /** Updates only lastSeen (and marks the user signed in). */
    void touch(String uid, Instant lastSeen);

    /** Presence of up to `limit` users. */
    List<Presence> findAll(int limit);

    /** Everyone seen at or after `since` (they may still have signed out; the service filters). */
    List<Presence> findSeenSince(Instant since, int limit);
}
