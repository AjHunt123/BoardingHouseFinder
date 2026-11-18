package com.boardinghousefinder.controller;

import com.boardinghousefinder.dto.AdminDashboardResponse;
import com.boardinghousefinder.dto.ReservationResponse;
import com.boardinghousefinder.model.ReservationStatus;
import com.boardinghousefinder.service.AdminDashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** System statistics and reservation monitoring for administrators. */
@RestController
@RequestMapping(value = "/api/admin", produces = MediaType.APPLICATION_JSON_VALUE)
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminDashboardController {

    private final AdminDashboardService dashboardService;

    @GetMapping("/dashboard")
    public AdminDashboardResponse dashboard() {
        return dashboardService.dashboard();
    }

    /** GET /api/admin/reservations?status=PENDING&limit=50 */
    @GetMapping("/reservations")
    public List<ReservationResponse> reservations(@RequestParam(required = false) ReservationStatus status,
                                                  @RequestParam(defaultValue = "50") int limit) {
        return dashboardService.reservations(status, limit);
    }
}
