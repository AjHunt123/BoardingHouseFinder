package com.boardinghousefinder.controller;

import com.boardinghousefinder.dto.LandlordStatsResponse;
import com.boardinghousefinder.security.AuthenticatedUser;
import com.boardinghousefinder.service.LandlordStatsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(value = "/api/landlord/stats", produces = MediaType.APPLICATION_JSON_VALUE)
@PreAuthorize("hasRole('LANDLORD')")
@RequiredArgsConstructor
public class LandlordStatsController {

    private final LandlordStatsService statsService;

    @GetMapping
    public LandlordStatsResponse stats(@AuthenticationPrincipal AuthenticatedUser user) {
        return statsService.statsFor(user.uid());
    }
}
