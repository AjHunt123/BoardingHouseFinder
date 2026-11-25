package com.boardinghousefinder.repository.firestore;

import com.boardinghousefinder.model.ActivityEntry;
import com.boardinghousefinder.model.Role;
import com.boardinghousefinder.repository.ActivityRepository;
import com.google.cloud.Timestamp;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.Query;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Entries go to the global "activityLog" collection and to users/{uid}/activity. Each is read with a single
 * orderBy on "timestamp", so no composite Firestore index is needed.
 */
@Repository
@RequiredArgsConstructor
public class FirestoreActivityRepository implements ActivityRepository {

    private static final String GLOBAL = "activityLog";

    private final Firestore firestore;

    @Override
    public void save(ActivityEntry e) {
        String id = e.getId() != null ? e.getId() : "act-" + UUID.randomUUID().toString().substring(0, 12);
        Map<String, Object> map = new HashMap<>();
        map.put("uid", e.getUid());
        map.put("email", e.getEmail());
        map.put("role", e.getRole() == null ? null : e.getRole().name());
        map.put("action", e.getAction());
        map.put("timestamp", Timestamp.ofTimeSecondsAndNanos(e.getTimestamp().getEpochSecond(), e.getTimestamp().getNano()));
        FirestoreFutures.await(firestore.collection(GLOBAL).document(id).set(map));
        FirestoreFutures.await(firestore.collection("users").document(e.getUid())
                .collection("activity").document(id).set(map));
    }

    @Override
    public List<ActivityEntry> findRecent(int limit) {
        return read(firestore.collection(GLOBAL).orderBy("timestamp", Query.Direction.DESCENDING).limit(limit));
    }

    @Override
    public List<ActivityEntry> findByUser(String uid, int limit) {
        return read(firestore.collection("users").document(uid).collection("activity")
                .orderBy("timestamp", Query.Direction.DESCENDING).limit(limit));
    }

    private List<ActivityEntry> read(Query query) {
        return FirestoreFutures.await(query.get()).getDocuments().stream().map(this::fromSnapshot).toList();
    }

    private ActivityEntry fromSnapshot(DocumentSnapshot s) {
        String role = s.getString("role");
        Timestamp t = s.getTimestamp("timestamp");
        return ActivityEntry.builder()
                .id(s.getId())
                .uid(s.getString("uid"))
                .email(s.getString("email"))
                .role(role == null ? null : Role.valueOf(role))
                .action(s.getString("action"))
                .timestamp(t == null ? null : Instant.ofEpochSecond(t.getSeconds(), t.getNanos()))
                .build();
    }
}
