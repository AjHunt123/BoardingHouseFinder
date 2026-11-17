package com.boardinghousefinder.service;

import com.boardinghousefinder.model.BoardingHouse;
import com.boardinghousefinder.model.ListingStatus;
import com.boardinghousefinder.repository.ListingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Keeps the APPROVED listings in memory so every search does not re-read Firestore (the free plan
 * allows 50,000 reads a day). Every write through the services calls invalidate(), so changes
 * show up immediately. Callers must treat the returned objects as read-only.
 */
@Component
@RequiredArgsConstructor
public class ApprovedListingCache {

    private static final long TTL_MILLIS = 5 * 60 * 1000L;

    private final ListingRepository listingRepository;

    private volatile List<BoardingHouse> snapshot;
    private volatile long loadedAt;

    public List<BoardingHouse> get() {
        List<BoardingHouse> current = snapshot;
        if (current == null || System.currentTimeMillis() - loadedAt > TTL_MILLIS) {
            synchronized (this) {
                current = snapshot;
                if (current == null || System.currentTimeMillis() - loadedAt > TTL_MILLIS) {
                    current = List.copyOf(listingRepository.findByStatus(ListingStatus.APPROVED));
                    snapshot = current;
                    loadedAt = System.currentTimeMillis();
                }
            }
        }
        return current;
    }

    public void invalidate() {
        snapshot = null;
    }
}
