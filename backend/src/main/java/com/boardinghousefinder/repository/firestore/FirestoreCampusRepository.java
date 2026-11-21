package com.boardinghousefinder.repository.firestore;

import com.boardinghousefinder.model.Campus;
import com.boardinghousefinder.repository.CampusRepository;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class FirestoreCampusRepository implements CampusRepository {

    private static final String COLLECTION = "campuses";

    private final Firestore firestore;

    @Override
    public List<Campus> findAll() {
        return FirestoreFutures.await(firestore.collection(COLLECTION).get()).getDocuments().stream()
                .map(this::fromSnapshot)
                .sorted((a, b) -> a.getName().compareToIgnoreCase(b.getName()))
                .toList();
    }

    @Override
    public Optional<Campus> findById(String id) {
        DocumentSnapshot s = FirestoreFutures.await(firestore.collection(COLLECTION).document(id).get());
        return s.exists() ? Optional.of(fromSnapshot(s)) : Optional.empty();
    }

    @Override
    public Campus save(Campus campus) {
        DocumentReference ref = campus.getId() == null
                ? firestore.collection(COLLECTION).document(DocumentIds.next(DocumentIds.CAMPUS))
                : firestore.collection(COLLECTION).document(campus.getId());
        campus.setId(ref.getId());
        Map<String, Object> map = new HashMap<>();
        map.put("name", campus.getName());
        map.put("address", campus.getAddress());
        map.put("latitude", campus.getLatitude());
        map.put("longitude", campus.getLongitude());
        FirestoreFutures.await(ref.set(map));
        return campus;
    }

    private Campus fromSnapshot(DocumentSnapshot s) {
        Double lat = s.getDouble("latitude");
        Double lng = s.getDouble("longitude");
        return Campus.builder().id(s.getId()).name(s.getString("name")).address(s.getString("address"))
                .latitude(lat == null ? 0 : lat).longitude(lng == null ? 0 : lng).build();
    }
}
