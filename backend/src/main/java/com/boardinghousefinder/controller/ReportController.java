package com.boardinghousefinder.controller;

import com.boardinghousefinder.dto.ReportRequest;
import com.boardinghousefinder.dto.ReportResponse;
import com.boardinghousefinder.security.AuthenticatedUser;
import com.boardinghousefinder.service.ReportService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Students and landlords can report a listing or a review for an administrator to check. */
@RestController
@RequestMapping(value = "/api/reports", produces = MediaType.APPLICATION_JSON_VALUE)
@PreAuthorize("hasAnyRole('STUDENT','LANDLORD')")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ReportResponse create(@AuthenticationPrincipal AuthenticatedUser user,
                                 @Valid @RequestBody ReportRequest request) {
        return reportService.create(user.uid(), request);
    }

    @GetMapping("/mine")
    public List<ReportResponse> mine(@AuthenticationPrincipal AuthenticatedUser user) {
        return reportService.listMine(user.uid());
    }
}
