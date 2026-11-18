package com.boardinghousefinder.repository.firestore;

import com.boardinghousefinder.model.Reservation;
import com.boardinghousefinder.model.Review;
import com.boardinghousefinder.repository.DemoDataStore;
import com.google.cloud.Timestamp;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.WriteBatch;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/** Development only (not created in production). */
@Repository
@Profile("dev")
@RequiredArgsConstructor
public class FirestoreDemoDataStore implements DemoDataStore {

    private static final int BATCH_LIMIT = 400;
    private static final int IN_LIMIT = 10;

    private final Firestore firestore;

    private DocumentReference marker() {
        return firestore.collection("meta").document("demoSeed");
    }

    @Override
    public boolean hasMarker() {
        return FirestoreFutures.await(marker().get()).exists();
    }

    @Override
    public void writeMarker(int version) {
        FirestoreFutures.await(marker().set(Map.of("version", version, "seededAt", Timestamp.now())));
    }

    @Override
    public void saveReservation(Reservation r) {
        FirestoreFutures.await(firestore.collection(ReservationDocumentMapper.COLLECTION).document(r.getId())
                .set(ReservationDocumentMapper.toMap(r)));
    }

    @Override
    public void saveReview(Review r) {
        FirestoreFutures.await(firestore.collection(ReviewDocumentMapper.COLLECTION).document(r.getId())
                .set(ReviewDocumentMapper.toMap(r)));
    }

    @Override
    public void lockActive(String activeKey, String reservationId) {
        FirestoreFutures.await(firestore.collection(ReservationDocumentMapper.LOCK_COLLECTION).document(activeKey)
                .set(Map.of("reservationId", reservationId)));
    }

    @Override
    public void deleteDemoData(Collection<String> demoUserUids, Collection<String> demoListingIds,
                               Collection<String> demoReservationIds) {
        List<DocumentReference> refs = new ArrayList<>();

        // users, with their notifications and saved listings
        for (String uid : demoUserUids) {
            DocumentReference user = firestore.collection("users").document(uid);
            user.collection("notifications").listDocuments().forEach(refs::add);
            user.collection("saved").listDocuments().forEach(refs::add);
            refs.add(user);
            refs.add(firestore.collection("landlordVerifications").document("demo-verif-" + uid)); // harmless if absent
        }
        // landlord verification requests of demo landlords
        for (List<String> chunk : chunks(demoUserUids)) {
            FirestoreFutures.await(firestore.collection("landlordVerifications").whereIn("landlordId", chunk).get())
                    .getDocuments().forEach(d -> refs.add(d.getReference()));
        }
        // listings and everything that points at them
        for (String id : demoListingIds) {
            refs.add(firestore.collection(ListingDocumentMapper.COLLECTION).document(id));
        }
        for (List<String> chunk : chunks(demoListingIds)) {
            FirestoreFutures.await(firestore.collection(ReservationDocumentMapper.COLLECTION)
                    .whereIn("boardingHouseId", chunk).get()).getDocuments().forEach(d -> refs.add(d.getReference()));
            FirestoreFutures.await(firestore.collection(ReviewDocumentMapper.COLLECTION)
                    .whereIn("boardingHouseId", chunk).get()).getDocuments().forEach(d -> refs.add(d.getReference()));
            FirestoreFutures.await(firestore.collection("reports").whereIn("targetId", chunk).get())
                    .getDocuments().forEach(d -> refs.add(d.getReference()));
        }
        for (List<String> chunk : chunks(demoReservationIds)) {
            FirestoreFutures.await(firestore.collection("reports").whereIn("targetId", chunk).get())
                    .getDocuments().forEach(d -> refs.add(d.getReference()));
        }
        // "one active reservation" locks that belong to demo students
        FirestoreFutures.await(firestore.collection(ReservationDocumentMapper.LOCK_COLLECTION).get()).getDocuments()
                .stream().filter(d -> demoUserUids.stream().anyMatch(uid -> d.getId().startsWith(uid + "_")))
                .forEach(d -> refs.add(d.getReference()));
        refs.add(marker());

        for (int i = 0; i < refs.size(); i += BATCH_LIMIT) {
            WriteBatch batch = firestore.batch();
            refs.subList(i, Math.min(i + BATCH_LIMIT, refs.size())).forEach(batch::delete);
            FirestoreFutures.await(batch.commit());
        }
    }

    private List<List<String>> chunks(Collection<String> values) {
        List<String> all = new ArrayList<>(values);
        List<List<String>> result = new ArrayList<>();
        for (int i = 0; i < all.size(); i += IN_LIMIT) {
            result.add(all.subList(i, Math.min(i + IN_LIMIT, all.size())));
        }
        return result;
    }
}
