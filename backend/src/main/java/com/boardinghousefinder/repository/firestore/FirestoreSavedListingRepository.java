package com.boardinghousefinder.repository.firestore;

import com.boardinghousefinder.repository.SavedListingRepository;
import com.google.cloud.firestore.CollectionReference;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.QueryDocumentSnapshot;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** Saved listings live under the student: users/{uid}/saved/{listingId}. */
@Repository
@RequiredArgsConstructor
public class FirestoreSavedListingRepository implements SavedListingRepository {

    private final Firestore firestore;

    private CollectionReference collection(String studentId) {
        return firestore.collection("users").document(studentId).collection("saved");
    }

    @Override
    public void add(String studentId, String listingId) {
        FirestoreFutures.await(collection(studentId).document(listingId)
                .set(Map.of("savedAt", com.google.cloud.Timestamp.now())));
    }

    @Override
    public void remove(String studentId, String listingId) {
        FirestoreFutures.await(collection(studentId).document(listingId).delete());
    }

    @Override
    public Set<String> findListingIds(String studentId) {
        return FirestoreFutures.await(collection(studentId).get()).getDocuments().stream()
                .map(QueryDocumentSnapshot::getId).collect(Collectors.toSet());
    }
}
