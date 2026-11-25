package com.boardinghousefinder.repository.firestore;

import com.boardinghousefinder.model.Presence;
import com.boardinghousefinder.repository.PresenceRepository;
import com.google.cloud.Timestamp;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class FirestorePresenceRepository implements PresenceRepository {

    private static final String COLLECTION = "presence";

    private final Firestore firestore;

    @Override
    public Optional<Presence> findById(String uid) {
        DocumentSnapshot s = FirestoreFutures.await(firestore.collection(COLLECTION).document(uid).get());
        return s.exists() ? Optional.of(fromSnapshot(s)) : Optional.empty();
    }

    @Override
    public void save(Presence p) {
        Map<String, Object> map = new HashMap<>();
        map.put("loggedIn", p.isLoggedIn());
        map.put("lastSeen", toTimestamp(p.getLastSeen()));
        map.put("lastLoginAt", toTimestamp(p.getLastLoginAt()));
        map.put("lastLogoutAt", toTimestamp(p.getLastLogoutAt()));
        FirestoreFutures.await(firestore.collection(COLLECTION).document(p.getUid()).set(map));
    }

    @Override
    public void touch(String uid, Instant lastSeen) {
        Map<String, Object> map = new HashMap<>();
        map.put("loggedIn", true);
        map.put("lastSeen", toTimestamp(lastSeen));
        // set with merge so a missing document is created instead of failing
        FirestoreFutures.await(firestore.collection(COLLECTION).document(uid)
                .set(map, com.google.cloud.firestore.SetOptions.merge()));
    }

    @Override
    public List<Presence> findAll(int limit) {
        return FirestoreFutures.await(firestore.collection(COLLECTION).limit(limit).get())
                .getDocuments().stream().map(this::fromSnapshot).toList();
    }

    @Override
    public List<Presence> findSeenSince(Instant since, int limit) {
        return FirestoreFutures.await(firestore.collection(COLLECTION)
                        .whereGreaterThanOrEqualTo("lastSeen", toTimestamp(since)).limit(limit).get())
                .getDocuments().stream().map(this::fromSnapshot).toList();
    }

    private Presence fromSnapshot(DocumentSnapshot s) {
        return Presence.builder()
                .uid(s.getId())
                .loggedIn(Boolean.TRUE.equals(s.getBoolean("loggedIn")))
                .lastSeen(toInstant(s.getTimestamp("lastSeen")))
                .lastLoginAt(toInstant(s.getTimestamp("lastLoginAt")))
                .lastLogoutAt(toInstant(s.getTimestamp("lastLogoutAt")))
                .build();
    }

    private Timestamp toTimestamp(Instant i) {
        return i == null ? null : Timestamp.ofTimeSecondsAndNanos(i.getEpochSecond(), i.getNano());
    }

    private Instant toInstant(Timestamp t) {
        return t == null ? null : Instant.ofEpochSecond(t.getSeconds(), t.getNanos());
    }
}
