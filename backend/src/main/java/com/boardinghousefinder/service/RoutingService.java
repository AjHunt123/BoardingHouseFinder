package com.boardinghousefinder.service;

/**
 * Distance and travel time between two points. Today it is a free straight-line estimate; an
 * OpenRouteService (road distance) implementation can replace it later without touching callers.
 */
public interface RoutingService {

    RouteEstimate estimate(double fromLat, double fromLng, double toLat, double toLng);
}
