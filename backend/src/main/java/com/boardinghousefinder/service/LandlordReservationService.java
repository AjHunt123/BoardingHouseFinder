package com.boardinghousefinder.service;

import com.boardinghousefinder.dto.ReservationResponse;
import com.boardinghousefinder.model.ReservationStatus;

import java.util.List;

public interface LandlordReservationService {

    /** Reservations for the landlord's own listings; statusFilter may be null for all. */
    List<ReservationResponse> list(String landlordUid, ReservationStatus statusFilter);

    ReservationResponse approve(String landlordUid, String reservationId);

    ReservationResponse decline(String landlordUid, String reservationId, String note);

    /** The stay is over: APPROVED -> COMPLETED and the slot becomes free again. */
    ReservationResponse complete(String landlordUid, String reservationId);
}
