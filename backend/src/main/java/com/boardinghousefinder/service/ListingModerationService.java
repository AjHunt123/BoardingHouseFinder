package com.boardinghousefinder.service;

import com.boardinghousefinder.dto.ListingResponse;
import com.boardinghousefinder.model.ListingStatus;

import java.util.List;

/** Administrator decisions about listings. */
public interface ListingModerationService {

    List<ListingResponse> listByStatus(ListingStatus status);

    ListingResponse approve(String listingId);

    ListingResponse reject(String listingId, String reason);

    /** APPROVED -> SUSPENDED: the listing disappears from search and nearby. */
    ListingResponse suspend(String listingId, String reason);

    /** SUSPENDED -> APPROVED. */
    ListingResponse reinstate(String listingId);
}
