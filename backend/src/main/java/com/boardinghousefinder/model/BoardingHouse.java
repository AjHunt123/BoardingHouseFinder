package com.boardinghousefinder.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalDouble;

/** A boarding house listing: Firestore collection "boardingHouses". */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BoardingHouse {
    private String id;
    private String landlordId;
    private String name;
    private String description;
    private String addressLine;
    private String city;
    private double latitude;
    private double longitude;
    private String houseRules;
    private ListingStatus status;
    private String rejectionReason;
    @Builder.Default private List<String> photos = new ArrayList<>();
    @Builder.Default private List<String> amenityIds = new ArrayList<>();
    @Builder.Default private List<Room> rooms = new ArrayList<>();
    /** Radius of the proximity fence used by the Android app (default 300 m). */
    @Builder.Default private int geofenceRadiusM = 300;
    /** True for fictional demonstration listings. */
    private boolean demo;
    private double avgRating;
    private int reviewCount;
    /** Sum of all visible ratings, so the average can be recomputed exactly when a review is hidden or restored. */
    private int ratingSum;
    /** Lowest room price; kept up to date by recalculateSummary(). */
    private Double minPrice;
    private int totalAvailableSlots;
    private Instant createdAt;
    private Instant updatedAt;

    /** Recomputes minPrice and totalAvailableSlots from the rooms. Call after any room change. */
    public void recalculateSummary() {
        OptionalDouble min = rooms.stream().mapToDouble(Room::getMonthlyPrice).min();
        this.minPrice = min.isPresent() ? min.getAsDouble() : null;
        this.totalAvailableSlots = rooms.stream().mapToInt(Room::getAvailableSlots).sum();
    }

    /** Lowest price among rooms that still have a free slot, or null if none. */
    public Double minAvailablePrice() {
        OptionalDouble min = rooms.stream().filter(r -> r.getAvailableSlots() > 0)
                .mapToDouble(Room::getMonthlyPrice).min();
        return min.isPresent() ? min.getAsDouble() : null;
    }
}
