package com.boardinghousefinder.repository.firestore;

import com.boardinghousefinder.model.BoardingHouse;
import com.boardinghousefinder.model.Notification;
import com.boardinghousefinder.model.Reservation;
import com.boardinghousefinder.model.Review;
import com.boardinghousefinder.repository.DataTransaction;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.Transaction;

import java.util.Map;
import java.util.Optional;

/** The DataTransaction a service uses, backed by one Firestore transaction. Created per attempt. */
final class FirestoreDataTransaction implements DataTransaction {

    private final Firestore firestore;
    private final Transaction tx;

    FirestoreDataTransaction(Firestore firestore, Transaction tx) {
        this.firestore = firestore;
        this.tx = tx;
    }

    private DocumentReference ref(String collection, String id) {
        return firestore.collection(collection).document(id);
    }

    @Override
    public Optional<Reservation> getReservation(String id) {
        DocumentSnapshot s = FirestoreFutures.await(tx.get(ref(ReservationDocumentMapper.COLLECTION, id)));
        return s.exists() ? Optional.of(ReservationDocumentMapper.fromSnapshot(s)) : Optional.empty();
    }

    @Override
    public Optional<BoardingHouse> getListing(String id) {
        DocumentSnapshot s = FirestoreFutures.await(tx.get(ref(ListingDocumentMapper.COLLECTION, id)));
        return s.exists() ? Optional.of(ListingDocumentMapper.fromSnapshot(s)) : Optional.empty();
    }

    @Override
    public Optional<Review> getReview(String reservationId) {
        DocumentSnapshot s = FirestoreFutures.await(tx.get(ref(ReviewDocumentMapper.COLLECTION, reservationId)));
        return s.exists() ? Optional.of(ReviewDocumentMapper.fromSnapshot(s)) : Optional.empty();
    }

    @Override
    public boolean isActiveLocked(String activeKey) {
        return FirestoreFutures.await(tx.get(ref(ReservationDocumentMapper.LOCK_COLLECTION, activeKey))).exists();
    }

    @Override
    public String newReservationId() {
        return firestore.collection(ReservationDocumentMapper.COLLECTION).document(DocumentIds.next(DocumentIds.RESERVATION)).getId();
    }

    @Override
    public void saveReservation(Reservation r) {
        tx.set(ref(ReservationDocumentMapper.COLLECTION, r.getId()), ReservationDocumentMapper.toMap(r));
    }

    @Override
    public void saveListing(BoardingHouse h) {
        tx.set(ref(ListingDocumentMapper.COLLECTION, h.getId()), ListingDocumentMapper.toMap(h));
    }

    @Override
    public void saveReview(Review r) {
        tx.set(ref(ReviewDocumentMapper.COLLECTION, r.getId()), ReviewDocumentMapper.toMap(r));
    }

    @Override
    public void lockActive(String activeKey, String reservationId) {
        tx.set(ref(ReservationDocumentMapper.LOCK_COLLECTION, activeKey), Map.of("reservationId", reservationId));
    }

    @Override
    public void unlockActive(String activeKey) {
        tx.delete(ref(ReservationDocumentMapper.LOCK_COLLECTION, activeKey));
    }

    @Override
    public void addNotification(Notification n) {
        DocumentReference ref = NotificationDocumentMapper.collection(firestore, n.getUserId()).document(DocumentIds.next(DocumentIds.NOTIFICATION));
        n.setId(ref.getId());
        tx.set(ref, NotificationDocumentMapper.toMap(n));
    }
}
