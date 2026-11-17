package com.boardinghousefinder.service;

import com.boardinghousefinder.dto.ListingResponse;
import com.boardinghousefinder.dto.ListingSummaryResponse;

import java.util.List;

public interface SavedListingService {

    void save(String studentUid, String listingId);

    void remove(String studentUid, String listingId);

    /** Saved listings that are still APPROVED. */
    List<ListingSummaryResponse> list(String studentUid);

    /** Side-by-side details of 1 to 3 approved listings. */
    List<ListingResponse> compare(List<String> listingIds);
}
