package com.boardinghousefinder.service.impl;

import com.boardinghousefinder.service.HealthService;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class FirestoreHealthService implements HealthService {

    private final Firestore firestore;

    @Override
    public Map<String, Object> checkDatabase() {
        Map<String, Object> result = new LinkedHashMap<>();
        long start = System.currentTimeMillis();
        try {
            DocumentReference ref = firestore.collection("_health").document("ping");
            String stamp = Instant.now().toString();
            ref.set(Map.of("checkedAt", stamp)).get();
            DocumentSnapshot snapshot = ref.get().get();

            result.put("status", snapshot.exists() ? "UP" : "DOWN");
            result.put("database", "Firestore (default)");
            result.put("projectId", firestore.getOptions().getProjectId());
            result.put("roundTripMs", System.currentTimeMillis() - start);
            result.put("lastCheckedAt", snapshot.getString("checkedAt"));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            result.put("status", "DOWN");
            result.put("error", "Interrupted while contacting Firestore");
        } catch (Exception e) {
            log.warn("Firestore health check failed", e);
            result.put("status", "DOWN");
            result.put("error", e.getClass().getSimpleName() + ": " + e.getMessage());
        }
        return result;
    }
}
