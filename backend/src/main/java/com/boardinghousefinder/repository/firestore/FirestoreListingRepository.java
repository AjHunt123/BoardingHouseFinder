package com.boardinghousefinder.repository.firestore;

import com.boardinghousefinder.model.BoardingHouse;
import com.boardinghousefinder.model.ListingStatus;
import com.boardinghousefinder.repository.ListingRepository;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class FirestoreListingRepository implements ListingRepository {

    private final Firestore firestore;

    @Override
    public Optional<BoardingHouse> findById(String id) {
        DocumentSnapshot s = FirestoreFutures.await(
                firestore.collection(ListingDocumentMapper.COLLECTION).document(id).get());
        return s.exists() ? Optional.of(ListingDocumentMapper.fromSnapshot(s)) : Optional.empty();
    }

    @Override
    public List<BoardingHouse> findByStatus(ListingStatus status) {
        return FirestoreFutures.await(firestore.collection(ListingDocumentMapper.COLLECTION)
                        .whereEqualTo("status", status.name()).get())
                .getDocuments().stream().map(ListingDocumentMapper::fromSnapshot).toList();
    }

    @Override
    public List<BoardingHouse> findByLandlordId(String landlordId) {
        return FirestoreFutures.await(firestore.collection(ListingDocumentMapper.COLLECTION)
                        .whereEqualTo("landlordId", landlordId).get())
                .getDocuments().stream().map(ListingDocumentMapper::fromSnapshot).toList();
    }

    @Override
    public BoardingHouse save(BoardingHouse h) {
        DocumentReference ref = h.getId() == null
                ? firestore.collection(ListingDocumentMapper.COLLECTION).document(DocumentIds.next(DocumentIds.HOUSE))
                : firestore.collection(ListingDocumentMapper.COLLECTION).document(h.getId());
        h.setId(ref.getId());
        FirestoreFutures.await(ref.set(ListingDocumentMapper.toMap(h)));
        return h;
    }
}
