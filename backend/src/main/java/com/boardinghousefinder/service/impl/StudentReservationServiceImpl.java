package com.boardinghousefinder.service.impl;

import com.boardinghousefinder.dto.ReservationRequest;
import com.boardinghousefinder.dto.ReservationResponse;
import com.boardinghousefinder.exception.BadRequestException;
import com.boardinghousefinder.exception.ConflictException;
import com.boardinghousefinder.exception.NotFoundException;
import com.boardinghousefinder.mapper.ReservationMapper;
import com.boardinghousefinder.model.BoardingHouse;
import com.boardinghousefinder.model.ListingStatus;
import com.boardinghousefinder.model.Reservation;
import com.boardinghousefinder.model.ReservationStatus;
import com.boardinghousefinder.model.Room;
import com.boardinghousefinder.model.UserAccount;
import com.boardinghousefinder.repository.ReservationRepository;
import com.boardinghousefinder.repository.TransactionRunner;
import com.boardinghousefinder.repository.UserRepository;
import com.boardinghousefinder.service.ApprovedListingCache;
import com.boardinghousefinder.service.ReservationEmailService;
import com.boardinghousefinder.service.StudentReservationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class StudentReservationServiceImpl implements StudentReservationService {

    private static final ZoneId LOCAL_ZONE = ZoneId.of("Asia/Manila");

    private final TransactionRunner transactions;
    private final ReservationRepository reservationRepository;
    private final UserRepository userRepository;
    private final ReservationMapper mapper;
    private final ApprovedListingCache cache;
    private final ReservationEmailService emails;

    @Override
    public ReservationResponse request(String studentUid, ReservationRequest request) {
        if (request.moveInDate() != null && request.moveInDate().isBefore(LocalDate.now(LOCAL_ZONE))) {
            throw new BadRequestException("moveInDate cannot be in the past.");
        }
        UserAccount student = userRepository.findById(studentUid)
                .orElseThrow(() -> new NotFoundException("No profile exists for this account."));

        Reservation created = transactions.execute(tx -> {
            // 1) reads
            BoardingHouse listing = tx.getListing(request.listingId())
                    .filter(h -> h.getStatus() == ListingStatus.APPROVED)
                    .orElseThrow(() -> new NotFoundException("Listing not found."));
            Room room = RoomSlots.find(listing, request.roomId());
            if (room == null) {
                throw new NotFoundException("Room not found.");
            }
            if (room.getAvailableSlots() <= 0) {
                throw new ConflictException("This room has no free slots right now.");
            }
            String key = studentUid + "_" + room.getId();
            if (tx.isActiveLocked(key)) {
                throw new ConflictException("You already have an active reservation for this room.");
            }
            // 2) writes
            Instant now = Instant.now();
            Reservation reservation = Reservation.builder()
                    .id(tx.newReservationId())
                    .studentId(studentUid)
                    .studentName(student.getFullName())
                    .studentContactNumber(student.getContactNumber())
                    .landlordId(listing.getLandlordId())
                    .boardingHouseId(listing.getId())
                    .boardingHouseName(listing.getName())
                    .roomId(room.getId())
                    .roomLabel(room.getLabel())
                    .monthlyPrice(room.getMonthlyPrice())
                    .status(ReservationStatus.PENDING)
                    .moveInDate(request.moveInDate())
                    .message(request.message() == null || request.message().isBlank() ? null : request.message().trim())
                    .createdAt(now)
                    .updatedAt(now)
                    .build();
            tx.lockActive(key, reservation.getId());
            tx.saveReservation(reservation);
            tx.addNotification(ReservationNotices.newRequest(reservation, now));
            return reservation;
        });
        // Best effort: email the landlord after the request is saved (never throws, result not needed here).
        emails.notifyLandlordOfRequest(created);
        return mapper.forStudent(created);
    }

    @Override
    public List<ReservationResponse> listMine(String studentUid) {
        return reservationRepository.findByStudentId(studentUid).stream()
                .sorted(Comparator.comparing(Reservation::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .map(mapper::forStudent)
                .toList();
    }

    @Override
    public ReservationResponse cancel(String studentUid, String reservationId) {
        Reservation cancelled = transactions.execute(tx -> {
            // 1) reads
            Reservation reservation = tx.getReservation(reservationId)
                    .filter(r -> studentUid.equals(r.getStudentId()))
                    .orElseThrow(() -> new NotFoundException("Reservation not found."));
            if (reservation.getStatus() != ReservationStatus.PENDING
                    && reservation.getStatus() != ReservationStatus.APPROVED) {
                throw new ConflictException("Only pending or approved reservations can be cancelled.");
            }
            boolean wasApproved = reservation.getStatus() == ReservationStatus.APPROVED;
            BoardingHouse listing = wasApproved ? tx.getListing(reservation.getBoardingHouseId()).orElse(null) : null;
            // 2) writes
            Instant now = Instant.now();
            if (listing != null) {
                RoomSlots.change(listing, reservation.getRoomId(), +1, now); // the slot becomes free again
                tx.saveListing(listing);
            }
            reservation.setStatus(ReservationStatus.CANCELLED);
            reservation.setUpdatedAt(now);
            tx.saveReservation(reservation);
            tx.unlockActive(reservation.activeKey());
            tx.addNotification(ReservationNotices.cancelledByStudent(reservation, now));
            return reservation;
        });
        cache.invalidate();
        return mapper.forStudent(cancelled);
    }
}
