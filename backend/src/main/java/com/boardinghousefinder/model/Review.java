package com.boardinghousefinder.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** A rating and review. The document ID equals the reservation ID, so there can be only one review per stay. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Review {
    private String id;
    private String reservationId;
    private String studentId;
    private String studentName;
    private String boardingHouseId;
    private int rating;
    private String reviewText;
    private ReviewStatus status;
    private Instant createdAt;
    private Instant updatedAt;
}
