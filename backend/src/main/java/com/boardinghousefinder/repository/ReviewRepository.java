package com.boardinghousefinder.repository;

import com.boardinghousefinder.model.Review;

import java.util.List;

public interface ReviewRepository {

    /** Visible reviews of a listing, newest first. */
    List<Review> findVisibleByListing(String listingId, int limit);
}
