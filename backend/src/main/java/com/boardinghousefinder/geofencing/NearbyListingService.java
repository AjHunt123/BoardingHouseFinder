package com.boardinghousefinder.geofencing;

import com.boardinghousefinder.dto.NearbyListingResponse;

import java.util.List;

/** Finds listings near a point. Kept separate from other business logic, as the project requires. */
public interface NearbyListingService {

    /**
     * Returns APPROVED listings that still have a free room within radiusMeters of the point,
     * nearest first. The coordinates are used for this one calculation only and are never stored or logged.
     */
    List<NearbyListingResponse> findNearby(double latitude, double longitude, int radiusMeters);
}
