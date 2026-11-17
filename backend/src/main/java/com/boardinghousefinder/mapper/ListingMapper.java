package com.boardinghousefinder.mapper;

import com.boardinghousefinder.dto.AmenityResponse;
import com.boardinghousefinder.dto.CampusDistanceResponse;
import com.boardinghousefinder.dto.CampusResponse;
import com.boardinghousefinder.dto.ListingResponse;
import com.boardinghousefinder.dto.ListingSummaryResponse;
import com.boardinghousefinder.dto.NearbyListingResponse;
import com.boardinghousefinder.dto.RoomResponse;
import com.boardinghousefinder.model.Amenity;
import com.boardinghousefinder.model.BoardingHouse;
import com.boardinghousefinder.model.Campus;
import com.boardinghousefinder.model.Room;
import com.boardinghousefinder.service.RouteEstimate;
import com.boardinghousefinder.service.RoutingService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Converts stored objects into the responses clients see. Pure conversion, no database access. */
@Component
@RequiredArgsConstructor
public class ListingMapper {

    private final RoutingService routingService;

    public AmenityResponse toAmenity(Amenity a) {
        return new AmenityResponse(a.getId(), a.getName(), a.getIcon());
    }

    public CampusResponse toCampus(Campus c) {
        return new CampusResponse(c.getId(), c.getName(), c.getAddress(), c.getLatitude(), c.getLongitude());
    }

    public RoomResponse toRoom(Room r) {
        return new RoomResponse(r.getId(), r.getRoomType(), r.getLabel(), r.getMonthlyPrice(),
                r.getTotalSlots(), r.getAvailableSlots());
    }

    /** includeOwner = true only for the owning landlord and administrators. */
    public ListingResponse toDetail(BoardingHouse h, Map<String, Amenity> amenitiesById,
                                    List<Campus> campuses, boolean includeOwner) {
        List<AmenityResponse> amenities = h.getAmenityIds().stream()
                .map(amenitiesById::get).filter(Objects::nonNull).map(this::toAmenity).toList();
        List<CampusDistanceResponse> distances = campuses.stream()
                .map(c -> {
                    RouteEstimate e = routingService.estimate(h.getLatitude(), h.getLongitude(),
                            c.getLatitude(), c.getLongitude());
                    return new CampusDistanceResponse(c.getId(), c.getName(), e.distanceMeters(),
                            minutes(e.durationSeconds()), e.method());
                })
                .sorted(Comparator.comparingInt(CampusDistanceResponse::distanceMeters))
                .toList();
        return new ListingResponse(h.getId(), includeOwner ? h.getLandlordId() : null, h.getName(),
                h.getDescription(), h.getAddressLine(), h.getCity(), h.getLatitude(), h.getLongitude(),
                h.getHouseRules(), h.getStatus(), includeOwner ? h.getRejectionReason() : null,
                List.copyOf(h.getPhotos()), amenities, h.getGeofenceRadiusM(), h.getAvgRating(),
                h.getReviewCount(), h.getMinPrice(), h.getTotalAvailableSlots(),
                h.getRooms().stream().map(this::toRoom).toList(), distances, h.isDemo(),
                h.getCreatedAt(), h.getUpdatedAt());
    }

    public ListingSummaryResponse toSummary(BoardingHouse h, Integer distanceM, Integer travelMinutes) {
        return new ListingSummaryResponse(h.getId(), h.getName(), h.getAddressLine(), h.getCity(),
                h.getLatitude(), h.getLongitude(), h.getMinPrice(), h.getTotalAvailableSlots(),
                h.getAvgRating(), h.getReviewCount(),
                h.getPhotos().isEmpty() ? null : h.getPhotos().get(0),
                List.copyOf(h.getAmenityIds()), distanceM, travelMinutes);
    }

    public NearbyListingResponse toNearby(BoardingHouse h, int distanceMeters) {
        return new NearbyListingResponse(h.getId(), h.getName(), h.getLatitude(), h.getLongitude(),
                distanceMeters, h.minAvailablePrice(), h.getTotalAvailableSlots(),
                List.copyOf(h.getPhotos()), h.getGeofenceRadiusM());
    }

    public static int minutes(int seconds) {
        return Math.max(1, (int) Math.ceil(seconds / 60.0));
    }
}
