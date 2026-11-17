package com.boardinghousefinder.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

/** Fields the Android app needs for the proximity notification and its geofence. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record NearbyListingResponse(String boardingHouseId, String name, double latitude, double longitude,
                                    int distanceInMeters, Double monthlyPrice, int availableSlots,
                                    List<String> photos, int geofenceRadiusM) {
}
