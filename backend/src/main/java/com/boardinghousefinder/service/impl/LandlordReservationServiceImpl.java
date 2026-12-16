package com.boardinghousefinder.service.impl;

import com.boardinghousefinder.dto.ReservationResponse;
import com.boardinghousefinder.exception.ConflictException;
import com.boardinghousefinder.exception.NotFoundException;
import com.boardinghousefinder.integration.email.EmailResult;
import com.boardinghousefinder.mapper.ReservationMapper;
import com.boardinghousefinder.model.BoardingHouse;
import com.boardinghousefinder.model.Reservation;
import com.boardinghousefinder.model.ReservationStatus;
import com.boardinghousefinder.model.Room;
import com.boardinghousefinder.repository.ReservationRepository;
import com.boardinghousefinder.repository.TransactionRunner;
import com.boardinghousefinder.service.ApprovedListingCache;
import com.boardinghousefinder.service.LandlordReservationService;
import com.boardinghousefinder.service.ReservationEmailService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class LandlordReservationServiceImpl implements LandlordReservationService {

    private final TransactionRunner transactions;
    private final ReservationRepository reservationRepository;
    private final ReservationMapper mapper;
    private final ApprovedListingCache cache;
    private final ReservationEmailService emails;

    @Override
    public List<ReservationResponse> list(String landlordUid, ReservationStatus statusFilter) {
        return reservationRepository.findByLandlordId(landlordUid).stream()
                .filter(r -> statusFilter == null || r.getStatus() == statusFilter)
                .sorted(Comparator.comparing(Reservation::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .map(r -> mapper.forLandlord(r))
                .toList();
    }

    /**
     * Approving takes one slot. The check "is a slot still free?" and the slot change happen in the SAME
     * transaction, so two approvals can never both take the last slot (no overbooking).
     */
    @Override
    public ReservationResponse approve(String landlordUid, String reservationId) {
        Reservation approved = transactions.execute(tx -> {
            Reservation reservation = loadOwnedPending(tx.getReservation(reservationId), landlordUid, "approved");
            BoardingHouse listing = tx.getListing(reservation.getBoardingHouseId())
                    .orElseThrow(() -> new NotFoundException("Listing not found."));
            Room room = RoomSlots.find(listing, reservation.getRoomId());
            if (room == null) {
                throw new ConflictException("The room no longer exists.");
            }
            if (room.getAvailableSlots() <= 0) {
                throw new ConflictException("No free slot is left in this room.");
            }
            Instant now = Instant.now();
            RoomSlots.change(listing, reservation.getRoomId(), -1, now);
            tx.saveListing(listing);
            reservation.setStatus(ReservationStatus.APPROVED);
            reservation.setDecidedAt(now);
            reservation.setUpdatedAt(now);
            tx.saveReservation(reservation);
            tx.addNotification(ReservationNotices.approved(reservation, now));
            return reservation;
        });
        cache.invalidate();
        // The decision is already saved. The email copy goes to the external email system AFTER the
        // transaction, so a slow or broken email service can never undo or block an approval.
        EmailResult email = emails.notifyStudentApproved(approved);
        return mapper.forLandlord(approved, email.status().name());
    }

    @Override
    public ReservationResponse decline(String landlordUid, String reservationId, String note) {
        Reservation declined = transactions.execute(tx -> {
            Reservation reservation = loadOwnedPending(tx.getReservation(reservationId), landlordUid, "declined");
            Instant now = Instant.now();
            reservation.setStatus(ReservationStatus.DECLINED);
            reservation.setDecisionNote(note == null || note.isBlank() ? null : note.trim());
            reservation.setDecidedAt(now);
            reservation.setUpdatedAt(now);
            tx.saveReservation(reservation);
            tx.unlockActive(reservation.activeKey()); // the student may ask again later
            tx.addNotification(ReservationNotices.declined(reservation, now));
            return reservation;
        });
        EmailResult email = emails.notifyStudentDeclined(declined);
        return mapper.forLandlord(declined, email.status().name());
    }

    @Override
    public ReservationResponse complete(String landlordUid, String reservationId) {
        Reservation completed = transactions.execute(tx -> {
            Reservation reservation = tx.getReservation(reservationId)
                    .filter(r -> landlordUid.equals(r.getLandlordId()))
                    .orElseThrow(() -> new NotFoundException("Reservation not found."));
            if (reservation.getStatus() != ReservationStatus.APPROVED) {
                throw new ConflictException("Only approved reservations can be completed.");
            }
            BoardingHouse listing = tx.getListing(reservation.getBoardingHouseId()).orElse(null);
            Instant now = Instant.now();
            if (listing != null) {
                RoomSlots.change(listing, reservation.getRoomId(), +1, now);
                tx.saveListing(listing);
            }
            reservation.setStatus(ReservationStatus.COMPLETED);
            reservation.setUpdatedAt(now);
            tx.saveReservation(reservation);
            tx.unlockActive(reservation.activeKey());
            return reservation;
        });
        cache.invalidate();
        return mapper.forLandlord(completed);
    }

    /** Someone else's reservation looks like it does not exist (404). */
    private Reservation loadOwnedPending(java.util.Optional<Reservation> found, String landlordUid, String action) {
        Reservation reservation = found.filter(r -> landlordUid.equals(r.getLandlordId()))
                .orElseThrow(() -> new NotFoundException("Reservation not found."));
        if (reservation.getStatus() != ReservationStatus.PENDING) {
            throw new ConflictException("Only pending requests can be " + action + ".");
        }
        return reservation;
    }
}
