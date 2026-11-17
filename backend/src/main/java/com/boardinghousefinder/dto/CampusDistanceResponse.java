package com.boardinghousefinder.dto;

/** Distance and rough travel time from a listing to a campus. Currently a straight-line estimate. */
public record CampusDistanceResponse(String campusId, String campusName, int distanceMeters,
                                     int travelTimeMinutes, String method) {
}
