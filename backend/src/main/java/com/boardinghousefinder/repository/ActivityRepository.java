package com.boardinghousefinder.repository;

import com.boardinghousefinder.model.ActivityEntry;

import java.util.List;

public interface ActivityRepository {

    /** Saves the entry in the global log and in the user's own log. */
    void save(ActivityEntry entry);

    /** Newest first, across all users. */
    List<ActivityEntry> findRecent(int limit);

    /** Newest first, for one user. */
    List<ActivityEntry> findByUser(String uid, int limit);
}
