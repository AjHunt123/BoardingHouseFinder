package com.boardinghousefinder.dto;

import com.boardinghousefinder.model.ListingStatus;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.List;

/** Full listing details. landlordId and rejectionReason are only filled for the owner and administrators. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ListingResponse(String id, String landlordId, String name, String description,
                              String addressLine, String city, double latitude, double longitude,
                              String houseRules, ListingStatus status, String rejectionReason,
                              List<String> photos, List<AmenityResponse> amenities, int geofenceRadiusM,
                              double avgRating, int reviewCount, Double minPrice, int totalAvailableSlots,
                              List<RoomResponse> rooms, List<CampusDistanceResponse> campusDistances,
                              boolean demo, Instant createdAt, Instant updatedAt) {
}
