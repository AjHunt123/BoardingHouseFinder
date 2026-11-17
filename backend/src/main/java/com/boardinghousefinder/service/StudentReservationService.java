package com.boardinghousefinder.service;

import com.boardinghousefinder.dto.ReservationRequest;
import com.boardinghousefinder.dto.ReservationResponse;

import java.util.List;

public interface StudentReservationService {

    ReservationResponse request(String studentUid, ReservationRequest request);

    List<ReservationResponse> listMine(String studentUid);

    ReservationResponse cancel(String studentUid, String reservationId);
}
