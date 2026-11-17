package com.boardinghousefinder.service.impl;

import com.boardinghousefinder.geofencing.GeoMath;
import com.boardinghousefinder.service.RouteEstimate;
import com.boardinghousefinder.service.RoutingService;
import org.springframework.stereotype.Service;

/** Straight-line distance; travel time assumes roads are ~30% longer and an average speed of 20 km/h. */
@Service
public class StraightLineRoutingService implements RoutingService {

    private static final double DETOUR_FACTOR = 1.3;
    private static final double METERS_PER_SECOND = 20_000.0 / 3600.0;

    @Override
    public RouteEstimate estimate(double fromLat, double fromLng, double toLat, double toLng) {
        double straight = GeoMath.distanceMeters(fromLat, fromLng, toLat, toLng);
        int seconds = (int) Math.round(straight * DETOUR_FACTOR / METERS_PER_SECOND);
        return new RouteEstimate((int) Math.round(straight), seconds, "STRAIGHT_LINE");
    }
}
