package com.boardinghousefinder.repository.firestore;

import com.boardinghousefinder.model.BoardingHouse;
import com.boardinghousefinder.model.ListingStatus;
import com.boardinghousefinder.model.Room;
import com.boardinghousefinder.model.RoomType;
import com.boardinghousefinder.repository.ListingRepository;
import com.google.cloud.Timestamp;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class FirestoreListingRepository implements ListingRepository {

    private static final String COLLECTION = "boardingHouses";

    private final Firestore firestore;

    @Override
    public Optional<BoardingHouse> findById(String id) {
        DocumentSnapshot s = FirestoreFutures.await(firestore.collection(COLLECTION).document(id).get());
        return s.exists() ? Optional.of(fromSnapshot(s)) : Optional.empty();
    }

    @Override
    public List<BoardingHouse> findByStatus(ListingStatus status) {
        return FirestoreFutures.await(
                firestore.collection(COLLECTION).whereEqualTo("status", status.name()).get())
                .getDocuments().stream().map(this::fromSnapshot).toList();
    }

    @Override
    public List<BoardingHouse> findByLandlordId(String landlordId) {
        return FirestoreFutures.await(
                firestore.collection(COLLECTION).whereEqualTo("landlordId", landlordId).get())
                .getDocuments().stream().map(this::fromSnapshot).toList();
    }

    @Override
    public BoardingHouse save(BoardingHouse h) {
        DocumentReference ref = h.getId() == null
                ? firestore.collection(COLLECTION).document()
                : firestore.collection(COLLECTION).document(h.getId());
        h.setId(ref.getId());
        FirestoreFutures.await(ref.set(toMap(h)));
        return h;
    }

    // ---------- mapping ----------

    private Map<String, Object> toMap(BoardingHouse h) {
        Map<String, Object> m = new HashMap<>();
        m.put("landlordId", h.getLandlordId());
        m.put("name", h.getName());
        m.put("description", h.getDescription());
        m.put("addressLine", h.getAddressLine());
        m.put("city", h.getCity());
        m.put("latitude", h.getLatitude());
        m.put("longitude", h.getLongitude());
        m.put("houseRules", h.getHouseRules());
        m.put("status", h.getStatus().name());
        m.put("rejectionReason", h.getRejectionReason());
        m.put("photos", h.getPhotos());
        m.put("amenityIds", h.getAmenityIds());
        m.put("rooms", h.getRooms().stream().map(this::roomToMap).toList());
        m.put("geofenceRadiusM", h.getGeofenceRadiusM());
        m.put("demo", h.isDemo());
        m.put("avgRating", h.getAvgRating());
        m.put("reviewCount", h.getReviewCount());
        m.put("minPrice", h.getMinPrice());
        m.put("totalAvailableSlots", h.getTotalAvailableSlots());
        m.put("createdAt", toTimestamp(h.getCreatedAt()));
        m.put("updatedAt", toTimestamp(h.getUpdatedAt()));
        return m;
    }

    private Map<String, Object> roomToMap(Room r) {
        Map<String, Object> m = new HashMap<>();
        m.put("id", r.getId());
        m.put("roomType", r.getRoomType().name());
        m.put("label", r.getLabel());
        m.put("monthlyPrice", r.getMonthlyPrice());
        m.put("totalSlots", r.getTotalSlots());
        m.put("availableSlots", r.getAvailableSlots());
        return m;
    }

    private BoardingHouse fromSnapshot(DocumentSnapshot s) {
        List<Room> rooms = new ArrayList<>();
        Object rawRooms = s.get("rooms");
        if (rawRooms instanceof List<?> list) {
            for (Object o : list) {
                if (o instanceof Map<?, ?> m) {
                    rooms.add(Room.builder()
                            .id(String.valueOf(m.get("id")))
                            .roomType(RoomType.valueOf(String.valueOf(m.get("roomType"))))
                            .label(String.valueOf(m.get("label")))
                            .monthlyPrice(num(m.get("monthlyPrice")).doubleValue())
                            .totalSlots(num(m.get("totalSlots")).intValue())
                            .availableSlots(num(m.get("availableSlots")).intValue())
                            .build());
                }
            }
        }
        BoardingHouse h = BoardingHouse.builder()
                .id(s.getId())
                .landlordId(s.getString("landlordId"))
                .name(s.getString("name"))
                .description(s.getString("description"))
                .addressLine(s.getString("addressLine"))
                .city(s.getString("city"))
                .latitude(num(s.get("latitude")).doubleValue())
                .longitude(num(s.get("longitude")).doubleValue())
                .houseRules(s.getString("houseRules"))
                .status(ListingStatus.valueOf(s.getString("status")))
                .rejectionReason(s.getString("rejectionReason"))
                .photos(strings(s.get("photos")))
                .amenityIds(strings(s.get("amenityIds")))
                .rooms(rooms)
                .geofenceRadiusM(num(s.get("geofenceRadiusM")).intValue() == 0 ? 300 : num(s.get("geofenceRadiusM")).intValue())
                .demo(Boolean.TRUE.equals(s.getBoolean("demo")))
                .avgRating(num(s.get("avgRating")).doubleValue())
                .reviewCount(num(s.get("reviewCount")).intValue())
                .minPrice(s.get("minPrice") == null ? null : num(s.get("minPrice")).doubleValue())
                .totalAvailableSlots(num(s.get("totalAvailableSlots")).intValue())
                .createdAt(toInstant(s.getTimestamp("createdAt")))
                .updatedAt(toInstant(s.getTimestamp("updatedAt")))
                .build();
        return h;
    }

    private static Number num(Object value) {
        return value instanceof Number n ? n : 0;
    }

    private static List<String> strings(Object value) {
        List<String> result = new ArrayList<>();
        if (value instanceof List<?> list) {
            for (Object o : list) {
                result.add(String.valueOf(o));
            }
        }
        return result;
    }

    private Timestamp toTimestamp(Instant i) {
        return i == null ? null : Timestamp.ofTimeSecondsAndNanos(i.getEpochSecond(), i.getNano());
    }

    private Instant toInstant(Timestamp t) {
        return t == null ? null : Instant.ofEpochSecond(t.getSeconds(), t.getNanos());
    }
}
