package com.boardinghousefinder.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

/** One row of the search results. distanceToCampusM / travelTimeMinutes are filled when a campus was chosen. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ListingSummaryResponse(String id, String name, String addressLine, String city,
                                     double latitude, double longitude, Double minPrice,
                                     int totalAvailableSlots, double avgRating, int reviewCount,
                                     String coverPhoto, List<String> amenityIds,
                                     Integer distanceToCampusM, Integer travelTimeMinutes) {
}
