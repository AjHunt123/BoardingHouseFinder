package com.boardinghousefinder.repository;

import com.boardinghousefinder.model.Reservation;
import com.boardinghousefinder.model.ReservationStatus;

import java.util.List;
import java.util.Optional;

/** Plain reads of reservations. Changes that must be atomic go through TransactionRunner instead. */
public interface ReservationRepository {

    Optional<Reservation> findById(String id);

    List<Reservation> findByStudentId(String studentId);

    List<Reservation> findByLandlordId(String landlordId);

    int countByRoomAndStatus(String roomId, ReservationStatus status);

    /** Newest first. statusFilter may be null. */
    List<Reservation> findRecent(int limit, ReservationStatus statusFilter);
}
