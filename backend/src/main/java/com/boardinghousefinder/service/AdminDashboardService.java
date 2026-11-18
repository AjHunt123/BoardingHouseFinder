package com.boardinghousefinder.service;

import com.boardinghousefinder.dto.AdminDashboardResponse;
import com.boardinghousefinder.dto.ReservationResponse;
import com.boardinghousefinder.model.ReservationStatus;

import java.util.List;

public interface AdminDashboardService {

    AdminDashboardResponse dashboard();

    /** Monitoring: newest reservations across all listings. */
    List<ReservationResponse> reservations(ReservationStatus statusFilter, int limit);
}
