package com.boardinghousefinder.service.impl;

import com.boardinghousefinder.dto.LandlordStatsResponse;
import com.boardinghousefinder.model.BoardingHouse;
import com.boardinghousefinder.model.ListingStatus;
import com.boardinghousefinder.model.Reservation;
import com.boardinghousefinder.model.ReservationStatus;
import com.boardinghousefinder.model.Room;
import com.boardinghousefinder.repository.ListingRepository;
import com.boardinghousefinder.repository.ReservationRepository;
import com.boardinghousefinder.service.LandlordStatsService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class LandlordStatsServiceImpl implements LandlordStatsService {

    private final ListingRepository listingRepository;
    private final ReservationRepository reservationRepository;

    @Override
    public LandlordStatsResponse statsFor(String landlordUid) {
        List<BoardingHouse> listings = listingRepository.findByLandlordId(landlordUid);
        List<Reservation> reservations = reservationRepository.findByLandlordId(landlordUid);

        Map<String, Integer> byListingStatus = new LinkedHashMap<>();
        for (ListingStatus s : ListingStatus.values()) {
            byListingStatus.put(s.name(), (int) listings.stream().filter(h -> h.getStatus() == s).count());
        }
        Map<String, Integer> byReservationStatus = new LinkedHashMap<>();
        for (ReservationStatus s : ReservationStatus.values()) {
            byReservationStatus.put(s.name(), (int) reservations.stream().filter(r -> r.getStatus() == s).count());
        }
        int totalSlots = listings.stream().flatMap(h -> h.getRooms().stream()).mapToInt(Room::getTotalSlots).sum();
        int available = listings.stream().flatMap(h -> h.getRooms().stream()).mapToInt(Room::getAvailableSlots).sum();
        int reviews = listings.stream().mapToInt(BoardingHouse::getReviewCount).sum();
        double weighted = listings.stream().mapToDouble(h -> h.getAvgRating() * h.getReviewCount()).sum();
        double average = reviews == 0 ? 0 : Math.round(weighted / reviews * 100.0) / 100.0;
        return new LandlordStatsResponse(byListingStatus, byReservationStatus, totalSlots, available, average, reviews);
    }
}
