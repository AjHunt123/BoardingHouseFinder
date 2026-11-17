package com.boardinghousefinder.controller;

import com.boardinghousefinder.dto.ListingResponse;
import com.boardinghousefinder.dto.ListingSummaryResponse;
import com.boardinghousefinder.dto.NearbyListingResponse;
import com.boardinghousefinder.dto.PageResponse;
import com.boardinghousefinder.geofencing.NearbyListingService;
import com.boardinghousefinder.model.ListingSort;
import com.boardinghousefinder.model.RoomType;
import com.boardinghousefinder.service.ListingQueryService;
import com.boardinghousefinder.service.ListingSearchCriteria;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Browsing APPROVED listings: search with filters, listing details, and the nearby lookup for Android. */
@RestController
@RequestMapping(value = "/api/listings", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
public class ListingBrowseController {

    private final ListingQueryService queryService;
    private final NearbyListingService nearbyService;

    /**
     * GET /api/listings?q=&minPrice=&maxPrice=&roomType=&amenityIds=wifi,laundry&campusId=&maxDistanceM=
     *                  &minRating=&sort=NEWEST|PRICE_ASC|PRICE_DESC|DISTANCE|RATING&page=0&size=20
     */
    @GetMapping
    public PageResponse<ListingSummaryResponse> search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Double minPrice,
            @RequestParam(required = false) Double maxPrice,
            @RequestParam(required = false) RoomType roomType,
            @RequestParam(required = false) List<String> amenityIds,
            @RequestParam(required = false) String campusId,
            @RequestParam(required = false) Integer maxDistanceM,
            @RequestParam(required = false) Double minRating,
            @RequestParam(defaultValue = "NEWEST") ListingSort sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return queryService.search(new ListingSearchCriteria(q, minPrice, maxPrice, roomType, amenityIds,
                campusId, maxDistanceM, minRating, sort, page, size));
    }

    /**
     * GET /api/listings/nearby?latitude=&longitude=&radius=300 (students only).
     * Approved listings with free rooms around the student's position, nearest first.
     * The position is used for this request only; it is not stored or logged.
     */
    @GetMapping("/nearby")
    @PreAuthorize("hasRole('STUDENT')")
    public List<NearbyListingResponse> nearby(@RequestParam double latitude,
                                              @RequestParam double longitude,
                                              @RequestParam(defaultValue = "300") int radius) {
        return nearbyService.findNearby(latitude, longitude, radius);
    }

    @GetMapping("/{id}")
    public ListingResponse detail(@PathVariable String id) {
        return queryService.getApproved(id);
    }
}
