package com.boardinghousefinder.service.impl;

import com.boardinghousefinder.dto.AdminDashboardResponse;
import com.boardinghousefinder.dto.ReservationResponse;
import com.boardinghousefinder.mapper.ReservationMapper;
import com.boardinghousefinder.model.AccountStatus;
import com.boardinghousefinder.model.ListingStatus;
import com.boardinghousefinder.model.ReportStatus;
import com.boardinghousefinder.model.ReservationStatus;
import com.boardinghousefinder.model.Role;
import com.boardinghousefinder.model.ReviewStatus;
import com.boardinghousefinder.repository.ReservationRepository;
import com.boardinghousefinder.repository.StatsRepository;
import com.boardinghousefinder.service.AdminDashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AdminDashboardServiceImpl implements AdminDashboardService {

    private static final int MAX_RESERVATIONS = 200;

    private final StatsRepository statsRepository;
    private final ReservationRepository reservationRepository;
    private final ReservationMapper reservationMapper;

    @Override
    public AdminDashboardResponse dashboard() {
        Map<String, Integer> verifications = statsRepository.countByField("landlordVerifications", "status");
        return new AdminDashboardResponse(
                counts("users", "role", Role.values()),
                counts("users", "accountStatus", AccountStatus.values()),
                counts("boardingHouses", "status", ListingStatus.values()),
                counts("reservations", "status", ReservationStatus.values()),
                counts("reports", "status", ReportStatus.values()),
                counts("reviews", "status", ReviewStatus.values()),
                verifications.getOrDefault("PENDING", 0),
                Instant.now());
    }

    @Override
    public List<ReservationResponse> reservations(ReservationStatus statusFilter, int limit) {
        int capped = Math.max(1, Math.min(limit, MAX_RESERVATIONS));
        return reservationRepository.findRecent(capped, statusFilter).stream()
                .map(reservationMapper::forLandlord)
                .toList();
    }

    /** Every possible value appears in the result, with 0 when there are none. */
    private Map<String, Integer> counts(String collection, String field, Enum<?>[] values) {
        Map<String, Integer> raw = statsRepository.countByField(collection, field);
        Map<String, Integer> result = new LinkedHashMap<>();
        for (Enum<?> value : values) {
            result.put(value.name(), raw.getOrDefault(value.name(), 0));
        }
        return result;
    }
}
