package com.boardinghousefinder.repository;

import com.boardinghousefinder.model.Review;

import java.util.List;
import java.util.Optional;

public interface ReviewRepository {

    Optional<Review> findById(String id);

    /** Visible reviews of a listing, newest first. */
    List<Review> findVisibleByListing(String listingId, int limit);
}
