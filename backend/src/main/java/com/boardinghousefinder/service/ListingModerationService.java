package com.boardinghousefinder.service;

import com.boardinghousefinder.dto.ListingResponse;
import com.boardinghousefinder.model.ListingStatus;

import java.util.List;

/** Administrator decisions about listings. */
public interface ListingModerationService {

    List<ListingResponse> listByStatus(ListingStatus status);

    ListingResponse approve(String listingId);

    ListingResponse reject(String listingId, String reason);
}
