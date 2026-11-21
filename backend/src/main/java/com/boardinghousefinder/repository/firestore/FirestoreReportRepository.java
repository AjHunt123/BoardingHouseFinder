package com.boardinghousefinder.repository.firestore;

import com.boardinghousefinder.model.Report;
import com.boardinghousefinder.model.ReportStatus;
import com.boardinghousefinder.model.ReportTargetType;
import com.boardinghousefinder.repository.ReportRepository;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static com.boardinghousefinder.repository.firestore.FirestoreValues.toInstant;
import static com.boardinghousefinder.repository.firestore.FirestoreValues.toTimestamp;

@Repository
@RequiredArgsConstructor
public class FirestoreReportRepository implements ReportRepository {

    private static final String COLLECTION = "reports";

    private final Firestore firestore;

    @Override
    public Report save(Report r) {
        DocumentReference ref = r.getId() == null
                ? firestore.collection(COLLECTION).document(DocumentIds.next(DocumentIds.REPORT))
                : firestore.collection(COLLECTION).document(r.getId());
        r.setId(ref.getId());
        Map<String, Object> m = new HashMap<>();
        m.put("reporterId", r.getReporterId());
        m.put("reporterName", r.getReporterName());
        m.put("targetType", r.getTargetType().name());
        m.put("targetId", r.getTargetId());
        m.put("targetLabel", r.getTargetLabel());
        m.put("reason", r.getReason());
        m.put("details", r.getDetails());
        m.put("status", r.getStatus().name());
        m.put("resolutionNote", r.getResolutionNote());
        m.put("handledBy", r.getHandledBy());
        m.put("resolvedAt", toTimestamp(r.getResolvedAt()));
        m.put("createdAt", toTimestamp(r.getCreatedAt()));
        m.put("updatedAt", toTimestamp(r.getUpdatedAt()));
        FirestoreFutures.await(ref.set(m));
        return r;
    }

    @Override
    public Optional<Report> findById(String id) {
        DocumentSnapshot s = FirestoreFutures.await(firestore.collection(COLLECTION).document(id).get());
        return s.exists() ? Optional.of(fromSnapshot(s)) : Optional.empty();
    }

    @Override
    public List<Report> findByStatus(ReportStatus status) {
        return FirestoreFutures.await(firestore.collection(COLLECTION).whereEqualTo("status", status.name()).get())
                .getDocuments().stream().map(this::fromSnapshot).toList();
    }

    @Override
    public List<Report> findByReporter(String reporterId) {
        return FirestoreFutures.await(firestore.collection(COLLECTION).whereEqualTo("reporterId", reporterId).get())
                .getDocuments().stream().map(this::fromSnapshot).toList();
    }

    private Report fromSnapshot(DocumentSnapshot s) {
        return Report.builder()
                .id(s.getId())
                .reporterId(s.getString("reporterId"))
                .reporterName(s.getString("reporterName"))
                .targetType(ReportTargetType.valueOf(s.getString("targetType")))
                .targetId(s.getString("targetId"))
                .targetLabel(s.getString("targetLabel"))
                .reason(s.getString("reason"))
                .details(s.getString("details"))
                .status(ReportStatus.valueOf(s.getString("status")))
                .resolutionNote(s.getString("resolutionNote"))
                .handledBy(s.getString("handledBy"))
                .resolvedAt(toInstant(s.getTimestamp("resolvedAt")))
                .createdAt(toInstant(s.getTimestamp("createdAt")))
                .updatedAt(toInstant(s.getTimestamp("updatedAt")))
                .build();
    }
}
