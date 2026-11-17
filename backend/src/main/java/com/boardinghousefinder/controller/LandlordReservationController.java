package com.boardinghousefinder.controller;

import com.boardinghousefinder.dto.DecisionRequest;
import com.boardinghousefinder.dto.ReservationResponse;
import com.boardinghousefinder.model.ReservationStatus;
import com.boardinghousefinder.security.AuthenticatedUser;
import com.boardinghousefinder.service.LandlordReservationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Reservation requests for the landlord's own listings: review, approve, decline, complete. */
@RestController
@RequestMapping(value = "/api/landlord/reservations", produces = MediaType.APPLICATION_JSON_VALUE)
@PreAuthorize("hasRole('LANDLORD')")
@RequiredArgsConstructor
public class LandlordReservationController {

    private final LandlordReservationService reservationService;

    /** GET /api/landlord/reservations?status=PENDING (status is optional). */
    @GetMapping
    public List<ReservationResponse> list(@AuthenticationPrincipal AuthenticatedUser user,
                                          @RequestParam(required = false) ReservationStatus status) {
        return reservationService.list(user.uid(), status);
    }

    @PostMapping("/{id}/approve")
    public ReservationResponse approve(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable String id) {
        return reservationService.approve(user.uid(), id);
    }

    @PostMapping(value = "/{id}/decline")
    public ReservationResponse decline(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable String id,
                                       @Valid @RequestBody(required = false) DecisionRequest request) {
        return reservationService.decline(user.uid(), id, request == null ? null : request.note());
    }

    @PostMapping("/{id}/complete")
    public ReservationResponse complete(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable String id) {
        return reservationService.complete(user.uid(), id);
    }
}
