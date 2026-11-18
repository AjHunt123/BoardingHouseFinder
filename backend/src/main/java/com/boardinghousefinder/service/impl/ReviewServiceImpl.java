package com.boardinghousefinder.service.impl;

import com.boardinghousefinder.dto.ReviewRequest;
import com.boardinghousefinder.dto.ReviewResponse;
import com.boardinghousefinder.exception.ConflictException;
import com.boardinghousefinder.exception.NotFoundException;
import com.boardinghousefinder.model.BoardingHouse;
import com.boardinghousefinder.model.ListingStatus;
import com.boardinghousefinder.model.Reservation;
import com.boardinghousefinder.model.ReservationStatus;
import com.boardinghousefinder.model.Review;
import com.boardinghousefinder.model.ReviewStatus;
import com.boardinghousefinder.model.UserAccount;
import com.boardinghousefinder.repository.ListingRepository;
import com.boardinghousefinder.repository.ReviewRepository;
import com.boardinghousefinder.repository.TransactionRunner;
import com.boardinghousefinder.repository.UserRepository;
import com.boardinghousefinder.service.ApprovedListingCache;
import com.boardinghousefinder.service.ReviewService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReviewServiceImpl implements ReviewService {

    private static final int MAX_REVIEWS = 100;

    private final TransactionRunner transactions;
    private final UserRepository userRepository;
    private final ReviewRepository reviewRepository;
    private final ListingRepository listingRepository;
    private final ApprovedListingCache cache;

    /**
     * Only the student of an APPROVED or COMPLETED reservation can review it, once. The review and the
     * listing's new average rating are saved together in one transaction.
     */
    @Override
    public ReviewResponse create(String studentUid, ReviewRequest request) {
        UserAccount student = userRepository.findById(studentUid)
                .orElseThrow(() -> new NotFoundException("No profile exists for this account."));

        Review saved = transactions.execute(tx -> {
            Reservation reservation = tx.getReservation(request.reservationId())
                    .filter(r -> studentUid.equals(r.getStudentId()))
                    .orElseThrow(() -> new NotFoundException("Reservation not found."));
            boolean existing = tx.getReview(request.reservationId()).isPresent();
            BoardingHouse listing = tx.getListing(reservation.getBoardingHouseId())
                    .orElseThrow(() -> new NotFoundException("Listing not found."));
            if (reservation.getStatus() != ReservationStatus.APPROVED
                    && reservation.getStatus() != ReservationStatus.COMPLETED) {
                throw new ConflictException("Only approved or completed stays can be reviewed.");
            }
            if (existing) {
                throw new ConflictException("You already reviewed this stay.");
            }
            Instant now = Instant.now();
            Review review = Review.builder()
                    .id(reservation.getId())
                    .reservationId(reservation.getId())
                    .studentId(studentUid)
                    .studentName(student.getFullName())
                    .boardingHouseId(listing.getId())
                    .rating(request.rating())
                    .reviewText(request.reviewText() == null || request.reviewText().isBlank()
                            ? null : request.reviewText().trim())
                    .status(ReviewStatus.VISIBLE)
                    .createdAt(now)
                    .updatedAt(now)
                    .build();
            int count = listing.getReviewCount() + 1;
            int sum = listing.getRatingSum() + request.rating();
            listing.setReviewCount(count);
            listing.setRatingSum(sum);
            listing.setAvgRating(Math.round((double) sum / count * 100.0) / 100.0);
            listing.setUpdatedAt(now);
            tx.saveListing(listing);
            tx.saveReview(review);
            return review;
        });
        cache.invalidate();
        return toResponse(saved);
    }

    @Override
    public List<ReviewResponse> listForListing(String listingId) {
        listingRepository.findById(listingId)
                .filter(h -> h.getStatus() == ListingStatus.APPROVED)
                .orElseThrow(() -> new NotFoundException("Listing not found."));
        return reviewRepository.findVisibleByListing(listingId, MAX_REVIEWS).stream().map(this::toResponse).toList();
    }

    private ReviewResponse toResponse(Review r) {
        return new ReviewResponse(r.getId(), r.getBoardingHouseId(), NameFormat.shortName(r.getStudentName()),
                r.getRating(), r.getReviewText(), r.getCreatedAt());
    }
}
