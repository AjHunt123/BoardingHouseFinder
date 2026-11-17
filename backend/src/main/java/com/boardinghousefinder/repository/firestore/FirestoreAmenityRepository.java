package com.boardinghousefinder.repository.firestore;

import com.boardinghousefinder.model.Amenity;
import com.boardinghousefinder.repository.AmenityRepository;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
@RequiredArgsConstructor
public class FirestoreAmenityRepository implements AmenityRepository {

    private static final String COLLECTION = "amenities";

    private final Firestore firestore;

    @Override
    public List<Amenity> findAll() {
        return FirestoreFutures.await(firestore.collection(COLLECTION).get()).getDocuments().stream()
                .map(this::fromSnapshot)
                .sorted((a, b) -> a.getName().compareToIgnoreCase(b.getName()))
                .toList();
    }

    @Override
    public void save(Amenity amenity) {
        Map<String, Object> map = new HashMap<>();
        map.put("name", amenity.getName());
        map.put("icon", amenity.getIcon());
        FirestoreFutures.await(firestore.collection(COLLECTION).document(amenity.getId()).set(map));
    }

    private Amenity fromSnapshot(DocumentSnapshot s) {
        return new Amenity(s.getId(), s.getString("name"), s.getString("icon"));
    }
}
