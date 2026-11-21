package com.boardinghousefinder.repository.firestore;

import com.boardinghousefinder.model.LandlordVerification;
import com.boardinghousefinder.model.VerificationStatus;
import com.boardinghousefinder.repository.LandlordVerificationRepository;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.boardinghousefinder.repository.firestore.FirestoreValues.toInstant;
import static com.boardinghousefinder.repository.firestore.FirestoreValues.toTimestamp;

@Repository
@RequiredArgsConstructor
public class FirestoreLandlordVerificationRepository implements LandlordVerificationRepository {

    private static final String COLLECTION = "landlordVerifications";

    private final Firestore firestore;

    @Override
    public LandlordVerification save(LandlordVerification v) {
        DocumentReference ref = v.getId() == null
                ? firestore.collection(COLLECTION).document(DocumentIds.next(DocumentIds.VERIFICATION))
                : firestore.collection(COLLECTION).document(v.getId());
        v.setId(ref.getId());
        Map<String, Object> m = new HashMap<>();
        m.put("landlordId", v.getLandlordId());
        m.put("landlordName", v.getLandlordName());
        m.put("landlordEmail", v.getLandlordEmail());
        m.put("idDocumentUrl", v.getIdDocumentUrl());
        m.put("ownershipDocumentUrl", v.getOwnershipDocumentUrl());
        m.put("notes", v.getNotes());
        m.put("status", v.getStatus().name());
        m.put("remarks", v.getRemarks());
        m.put("reviewedBy", v.getReviewedBy());
        m.put("reviewedAt", toTimestamp(v.getReviewedAt()));
        m.put("createdAt", toTimestamp(v.getCreatedAt()));
        m.put("updatedAt", toTimestamp(v.getUpdatedAt()));
        FirestoreFutures.await(ref.set(m));
        return v;
    }

    @Override
    public List<LandlordVerification> findByLandlord(String landlordId) {
        return FirestoreFutures.await(firestore.collection(COLLECTION).whereEqualTo("landlordId", landlordId).get())
                .getDocuments().stream().map(this::fromSnapshot).toList();
    }

    @Override
    public List<LandlordVerification> findByStatus(VerificationStatus status) {
        return FirestoreFutures.await(firestore.collection(COLLECTION).whereEqualTo("status", status.name()).get())
                .getDocuments().stream().map(this::fromSnapshot).toList();
    }

    private LandlordVerification fromSnapshot(DocumentSnapshot s) {
        return LandlordVerification.builder()
                .id(s.getId())
                .landlordId(s.getString("landlordId"))
                .landlordName(s.getString("landlordName"))
                .landlordEmail(s.getString("landlordEmail"))
                .idDocumentUrl(s.getString("idDocumentUrl"))
                .ownershipDocumentUrl(s.getString("ownershipDocumentUrl"))
                .notes(s.getString("notes"))
                .status(VerificationStatus.valueOf(s.getString("status")))
                .remarks(s.getString("remarks"))
                .reviewedBy(s.getString("reviewedBy"))
                .reviewedAt(toInstant(s.getTimestamp("reviewedAt")))
                .createdAt(toInstant(s.getTimestamp("createdAt")))
                .updatedAt(toInstant(s.getTimestamp("updatedAt")))
                .build();
    }
}
