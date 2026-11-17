package com.boardinghousefinder.repository;

import java.util.Set;

public interface SavedListingRepository {

    void add(String studentId, String listingId);

    void remove(String studentId, String listingId);

    Set<String> findListingIds(String studentId);
}
