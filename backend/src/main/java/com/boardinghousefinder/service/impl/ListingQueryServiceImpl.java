package com.boardinghousefinder.service.impl;

import com.boardinghousefinder.dto.ListingResponse;
import com.boardinghousefinder.dto.ListingSummaryResponse;
import com.boardinghousefinder.dto.PageResponse;
import com.boardinghousefinder.exception.BadRequestException;
import com.boardinghousefinder.exception.NotFoundException;
import com.boardinghousefinder.mapper.ListingMapper;
import com.boardinghousefinder.mapper.ListingViewAssembler;
import com.boardinghousefinder.model.BoardingHouse;
import com.boardinghousefinder.model.Campus;
import com.boardinghousefinder.model.ListingSort;
import com.boardinghousefinder.model.ListingStatus;
import com.boardinghousefinder.repository.ListingRepository;
import com.boardinghousefinder.service.ApprovedListingCache;
import com.boardinghousefinder.service.ListingQueryService;
import com.boardinghousefinder.service.ListingSearchCriteria;
import com.boardinghousefinder.service.ReferenceDataService;
import com.boardinghousefinder.service.RouteEstimate;
import com.boardinghousefinder.service.RoutingService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class ListingQueryServiceImpl implements ListingQueryService {

    private static final int MAX_PAGE_SIZE = 50;

    private final ApprovedListingCache cache;
    private final ListingRepository listingRepository;
    private final ReferenceDataService referenceData;
    private final RoutingService routingService;
    private final ListingMapper mapper;
    private final ListingViewAssembler assembler;

    /** A listing plus its distance to the chosen campus (null when no campus was chosen). */
    private record Candidate(BoardingHouse house, Integer distanceM, Integer travelMinutes) {
    }

    @Override
    public PageResponse<ListingSummaryResponse> search(ListingSearchCriteria c) {
        validate(c);
        Campus campus = c.campusId() == null ? null : loadCampus(c.campusId());

        List<Candidate> matches = cache.get().stream()
                .filter(h -> matchesText(h, c.q()))
                .filter(h -> matchesRooms(h, c))
                .filter(h -> h.getAmenityIds().containsAll(c.amenityIds() == null ? List.of() : c.amenityIds()))
                .filter(h -> c.minRating() == null || h.getAvgRating() >= c.minRating())
                .map(h -> toCandidate(h, campus))
                .filter(x -> c.maxDistanceM() == null || x.distanceM() <= c.maxDistanceM())
                .sorted(comparator(c.sort()))
                .toList();

        int from = Math.min(c.page() * c.size(), matches.size());
        int to = Math.min(from + c.size(), matches.size());
        List<ListingSummaryResponse> items = matches.subList(from, to).stream()
                .map(x -> mapper.toSummary(x.house(), x.distanceM(), x.travelMinutes()))
                .toList();
        int totalPages = (int) Math.ceil(matches.size() / (double) c.size());
        return new PageResponse<>(items, c.page(), c.size(), matches.size(), totalPages);
    }

    @Override
    public ListingResponse getApproved(String listingId) {
        BoardingHouse listing = listingRepository.findById(listingId)
                .filter(h -> h.getStatus() == ListingStatus.APPROVED)
                .orElseThrow(() -> new NotFoundException("Listing not found."));
        return assembler.detail(listing, false);
    }

    // ---------- helpers ----------

    private void validate(ListingSearchCriteria c) {
        if (c.page() < 0) {
            throw new BadRequestException("page must be 0 or higher.");
        }
        if (c.size() < 1 || c.size() > MAX_PAGE_SIZE) {
            throw new BadRequestException("size must be between 1 and " + MAX_PAGE_SIZE + ".");
        }
        if (c.minPrice() != null && c.maxPrice() != null && c.minPrice() > c.maxPrice()) {
            throw new BadRequestException("minPrice cannot be higher than maxPrice.");
        }
        if (c.maxDistanceM() != null && c.maxDistanceM() < 0) {
            throw new BadRequestException("maxDistanceM cannot be negative.");
        }
        if ((c.sort() == ListingSort.DISTANCE || c.maxDistanceM() != null) && c.campusId() == null) {
            throw new BadRequestException("campusId is required for distance sorting or filtering. See GET /api/campuses.");
        }
    }

    private Campus loadCampus(String campusId) {
        try {
            return referenceData.getCampus(campusId);
        } catch (NotFoundException e) {
            throw new BadRequestException("Unknown campusId. See GET /api/campuses.");
        }
    }

    private boolean matchesText(BoardingHouse h, String q) {
        if (q == null || q.isBlank()) {
            return true;
        }
        String needle = q.trim().toLowerCase(Locale.ROOT);
        return h.getName().toLowerCase(Locale.ROOT).contains(needle)
                || h.getAddressLine().toLowerCase(Locale.ROOT).contains(needle)
                || h.getCity().toLowerCase(Locale.ROOT).contains(needle);
    }

    /** Price range and room type must be satisfied by the SAME room. */
    private boolean matchesRooms(BoardingHouse h, ListingSearchCriteria c) {
        if (c.minPrice() == null && c.maxPrice() == null && c.roomType() == null) {
            return true;
        }
        return h.getRooms().stream().anyMatch(r ->
                (c.roomType() == null || r.getRoomType() == c.roomType())
                        && (c.minPrice() == null || r.getMonthlyPrice() >= c.minPrice())
                        && (c.maxPrice() == null || r.getMonthlyPrice() <= c.maxPrice()));
    }

    private Candidate toCandidate(BoardingHouse h, Campus campus) {
        if (campus == null) {
            return new Candidate(h, null, null);
        }
        RouteEstimate e = routingService.estimate(h.getLatitude(), h.getLongitude(),
                campus.getLatitude(), campus.getLongitude());
        return new Candidate(h, e.distanceMeters(), ListingMapper.minutes(e.durationSeconds()));
    }

    private Comparator<Candidate> comparator(ListingSort sort) {
        Comparator<Candidate> newest = Comparator.comparing(x -> x.house().getCreatedAt(),
                Comparator.nullsLast(Comparator.reverseOrder()));
        return switch (sort) {
            case PRICE_ASC -> Comparator.comparing((Candidate x) -> x.house().getMinPrice(),
                    Comparator.nullsLast(Comparator.naturalOrder())).thenComparing(newest);
            case PRICE_DESC -> Comparator.comparing((Candidate x) -> x.house().getMinPrice(),
                    Comparator.nullsLast(Comparator.reverseOrder())).thenComparing(newest);
            case DISTANCE -> Comparator.comparing((Candidate x) -> x.distanceM(),
                    Comparator.nullsLast(Comparator.naturalOrder())).thenComparing(newest);
            case RATING -> Comparator.comparingDouble((Candidate x) -> x.house().getAvgRating()).reversed()
                    .thenComparing(Comparator.comparingInt((Candidate x) -> x.house().getReviewCount()).reversed())
                    .thenComparing(newest);
            case NEWEST -> newest;
        };
    }
}
