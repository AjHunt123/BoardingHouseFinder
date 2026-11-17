package com.boardinghousefinder.controller;

import com.boardinghousefinder.dto.ReservationRequest;
import com.boardinghousefinder.dto.ReservationResponse;
import com.boardinghousefinder.security.AuthenticatedUser;
import com.boardinghousefinder.service.StudentReservationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** A student's reservation requests. The student id always comes from the login token. */
@RestController
@RequestMapping(value = "/api/reservations", produces = MediaType.APPLICATION_JSON_VALUE)
@PreAuthorize("hasRole('STUDENT')")
@RequiredArgsConstructor
public class StudentReservationController {

    private final StudentReservationService reservationService;

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ReservationResponse request(@AuthenticationPrincipal AuthenticatedUser user,
                                       @Valid @RequestBody ReservationRequest request) {
        return reservationService.request(user.uid(), request);
    }

    @GetMapping("/mine")
    public List<ReservationResponse> mine(@AuthenticationPrincipal AuthenticatedUser user) {
        return reservationService.listMine(user.uid());
    }

    @PostMapping("/{id}/cancel")
    public ReservationResponse cancel(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable String id) {
        return reservationService.cancel(user.uid(), id);
    }
}
