package com.boardinghousefinder.repository.firestore;

import com.boardinghousefinder.repository.StatsRepository;
import com.google.cloud.firestore.Firestore;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.Map;

@Repository
@RequiredArgsConstructor
public class FirestoreStatsRepository implements StatsRepository {

    private final Firestore firestore;

    /** Reads only the one field of each document (cheaper than reading everything). */
    @Override
    public Map<String, Integer> countByField(String collection, String field) {
        Map<String, Integer> counts = new HashMap<>();
        FirestoreFutures.await(firestore.collection(collection).select(field).get()).getDocuments()
                .forEach(d -> counts.merge(String.valueOf(d.getString(field)), 1, Integer::sum));
        return counts;
    }
}
