package com.boardinghousefinder.service.impl;

import com.boardinghousefinder.exception.ConflictException;
import com.boardinghousefinder.exception.NotFoundException;
import com.boardinghousefinder.model.BoardingHouse;
import com.boardinghousefinder.model.Review;
import com.boardinghousefinder.model.ReviewStatus;
import com.boardinghousefinder.repository.TransactionRunner;
import com.boardinghousefinder.service.ApprovedListingCache;
import com.boardinghousefinder.service.ReviewModerationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class ReviewModerationServiceImpl implements ReviewModerationService {

    private final TransactionRunner transactions;
    private final ApprovedListingCache cache;

    @Override
    public void hide(String reviewId) {
        change(reviewId, ReviewStatus.VISIBLE, ReviewStatus.HIDDEN, -1,
                "This review is already hidden.");
    }

    @Override
    public void restore(String reviewId) {
        change(reviewId, ReviewStatus.HIDDEN, ReviewStatus.VISIBLE, +1,
                "This review is not hidden.");
    }

    /** The review's new status and the listing's rating are saved together, in one transaction. */
    private void change(String reviewId, ReviewStatus expected, ReviewStatus updated, int direction, String conflictMessage) {
        transactions.execute(tx -> {
            Review review = tx.getReview(reviewId).orElseThrow(() -> new NotFoundException("Review not found."));
            BoardingHouse listing = tx.getListing(review.getBoardingHouseId()).orElse(null);
            if (review.getStatus() != expected) {
                throw new ConflictException(conflictMessage);
            }
            Instant now = Instant.now();
            review.setStatus(updated);
            review.setUpdatedAt(now);
            tx.saveReview(review);
            if (listing != null) {
                int count = Math.max(0, listing.getReviewCount() + direction);
                int sum = Math.max(0, listing.getRatingSum() + direction * review.getRating());
                listing.setReviewCount(count);
                listing.setRatingSum(sum);
                listing.setAvgRating(count == 0 ? 0 : Math.round((double) sum / count * 100.0) / 100.0);
                listing.setUpdatedAt(now);
                tx.saveListing(listing);
            }
            return null;
        });
        cache.invalidate();
    }
}
