package com.boardinghousefinder.service;

import com.boardinghousefinder.dto.ReviewRequest;
import com.boardinghousefinder.dto.ReviewResponse;

import java.util.List;

public interface ReviewService {

    ReviewResponse create(String studentUid, ReviewRequest request);

    /** Reviews of an APPROVED listing, newest first. */
    List<ReviewResponse> listForListing(String listingId);
}
