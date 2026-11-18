package com.boardinghousefinder.repository.firestore;

import com.boardinghousefinder.model.Review;
import com.boardinghousefinder.model.ReviewStatus;
import com.boardinghousefinder.repository.ReviewRepository;
import com.google.cloud.firestore.Firestore;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class FirestoreReviewRepository implements ReviewRepository {

    private final Firestore firestore;

    @Override
    public Optional<Review> findById(String id) {
        var s = FirestoreFutures.await(firestore.collection(ReviewDocumentMapper.COLLECTION).document(id).get());
        return s.exists() ? Optional.of(ReviewDocumentMapper.fromSnapshot(s)) : Optional.empty();
    }

    @Override
    public List<Review> findVisibleByListing(String listingId, int limit) {
        return FirestoreFutures.await(firestore.collection(ReviewDocumentMapper.COLLECTION)
                        .whereEqualTo("boardingHouseId", listingId).get())
                .getDocuments().stream()
                .map(ReviewDocumentMapper::fromSnapshot)
                .filter(r -> r.getStatus() == ReviewStatus.VISIBLE)
                .sorted(Comparator.comparing(Review::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(limit)
                .toList();
    }
}
