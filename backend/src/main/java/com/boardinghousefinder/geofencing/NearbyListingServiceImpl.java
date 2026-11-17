package com.boardinghousefinder.geofencing;

import com.boardinghousefinder.dto.NearbyListingResponse;
import com.boardinghousefinder.exception.BadRequestException;
import com.boardinghousefinder.mapper.ListingMapper;
import com.boardinghousefinder.service.ApprovedListingCache;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class NearbyListingServiceImpl implements NearbyListingService {

    static final int MIN_RADIUS_METERS = 50;
    static final int MAX_RADIUS_METERS = 20_000;
    private static final int MAX_RESULTS = 50;

    private final ApprovedListingCache cache;
    private final ListingMapper mapper;

    @Override
    public List<NearbyListingResponse> findNearby(double latitude, double longitude, int radiusMeters) {
        if (latitude < -90 || latitude > 90 || longitude < -180 || longitude > 180) {
            throw new BadRequestException("latitude must be between -90 and 90, and longitude between -180 and 180.");
        }
        if (radiusMeters < MIN_RADIUS_METERS || radiusMeters > MAX_RADIUS_METERS) {
            throw new BadRequestException("radius must be between " + MIN_RADIUS_METERS + " and "
                    + MAX_RADIUS_METERS + " meters.");
        }
        return cache.get().stream()
                .filter(h -> h.getTotalAvailableSlots() > 0) // fully occupied listings never notify
                .map(h -> Map.entry(h, GeoMath.distanceMeters(latitude, longitude, h.getLatitude(), h.getLongitude())))
                .filter(e -> e.getValue() <= radiusMeters)
                .sorted(Map.Entry.comparingByValue())
                .limit(MAX_RESULTS)
                .map(e -> mapper.toNearby(e.getKey(), (int) Math.round(e.getValue())))
                .toList();
    }
}
