package com.boardinghousefinder.repository.firestore;

import com.boardinghousefinder.model.Review;
import com.boardinghousefinder.model.ReviewStatus;
import com.google.cloud.firestore.DocumentSnapshot;

import java.util.HashMap;
import java.util.Map;

import static com.boardinghousefinder.repository.firestore.FirestoreValues.num;
import static com.boardinghousefinder.repository.firestore.FirestoreValues.toInstant;
import static com.boardinghousefinder.repository.firestore.FirestoreValues.toTimestamp;

final class ReviewDocumentMapper {

    static final String COLLECTION = "reviews";

    private ReviewDocumentMapper() {
    }

    static Map<String, Object> toMap(Review r) {
        Map<String, Object> m = new HashMap<>();
        m.put("reservationId", r.getReservationId());
        m.put("studentId", r.getStudentId());
        m.put("studentName", r.getStudentName());
        m.put("boardingHouseId", r.getBoardingHouseId());
        m.put("rating", r.getRating());
        m.put("reviewText", r.getReviewText());
        m.put("status", r.getStatus().name());
        m.put("createdAt", toTimestamp(r.getCreatedAt()));
        m.put("updatedAt", toTimestamp(r.getUpdatedAt()));
        return m;
    }

    static Review fromSnapshot(DocumentSnapshot s) {
        return Review.builder()
                .id(s.getId())
                .reservationId(s.getString("reservationId"))
                .studentId(s.getString("studentId"))
                .studentName(s.getString("studentName"))
                .boardingHouseId(s.getString("boardingHouseId"))
                .rating(num(s.get("rating")).intValue())
                .reviewText(s.getString("reviewText"))
                .status(ReviewStatus.valueOf(s.getString("status")))
                .createdAt(toInstant(s.getTimestamp("createdAt")))
                .updatedAt(toInstant(s.getTimestamp("updatedAt")))
                .build();
    }
}
