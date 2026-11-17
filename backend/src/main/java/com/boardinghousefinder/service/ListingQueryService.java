package com.boardinghousefinder.service;

import com.boardinghousefinder.dto.ListingResponse;
import com.boardinghousefinder.dto.ListingSummaryResponse;
import com.boardinghousefinder.dto.PageResponse;

/** What students (and anyone logged in) can see: APPROVED listings only. */
public interface ListingQueryService {

    PageResponse<ListingSummaryResponse> search(ListingSearchCriteria criteria);

    ListingResponse getApproved(String listingId);
}
