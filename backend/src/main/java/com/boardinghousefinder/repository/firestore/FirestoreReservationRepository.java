package com.boardinghousefinder.repository.firestore;

import com.boardinghousefinder.model.Reservation;
import com.boardinghousefinder.model.ReservationStatus;
import com.boardinghousefinder.repository.ReservationRepository;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class FirestoreReservationRepository implements ReservationRepository {

    private final Firestore firestore;

    @Override
    public Optional<Reservation> findById(String id) {
        DocumentSnapshot s = FirestoreFutures.await(
                firestore.collection(ReservationDocumentMapper.COLLECTION).document(id).get());
        return s.exists() ? Optional.of(ReservationDocumentMapper.fromSnapshot(s)) : Optional.empty();
    }

    @Override
    public List<Reservation> findByStudentId(String studentId) {
        return query("studentId", studentId);
    }

    @Override
    public List<Reservation> findByLandlordId(String landlordId) {
        return query("landlordId", landlordId);
    }

    @Override
    public int countByRoomAndStatus(String roomId, ReservationStatus status) {
        return (int) query("roomId", roomId).stream().filter(r -> r.getStatus() == status).count();
    }

    private List<Reservation> query(String field, String value) {
        return FirestoreFutures.await(firestore.collection(ReservationDocumentMapper.COLLECTION)
                        .whereEqualTo(field, value).get())
                .getDocuments().stream().map(ReservationDocumentMapper::fromSnapshot).toList();
    }
}
