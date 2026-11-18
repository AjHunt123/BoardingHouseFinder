package com.boardinghousefinder.controller;

import com.boardinghousefinder.dto.ListingResponse;
import com.boardinghousefinder.dto.RejectRequest;
import com.boardinghousefinder.model.ListingStatus;
import com.boardinghousefinder.service.ListingModerationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Administrators review submitted listings. (Reports, suspension and landlord verification come in Phase 4.) */
@RestController
@RequestMapping(value = "/api/admin/listings", produces = MediaType.APPLICATION_JSON_VALUE)
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminListingController {

    private final ListingModerationService moderationService;

    /** GET /api/admin/listings?status=PENDING (default PENDING). */
    @GetMapping
    public List<ListingResponse> list(@RequestParam(defaultValue = "PENDING") ListingStatus status) {
        return moderationService.listByStatus(status);
    }

    @PostMapping("/{id}/approve")
    public ListingResponse approve(@PathVariable String id) {
        return moderationService.approve(id);
    }

    /** Takes an approved listing offline. Body: {"reason": "..."}. */
    @PostMapping(value = "/{id}/suspend", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ListingResponse suspend(@PathVariable String id, @Valid @RequestBody RejectRequest request) {
        return moderationService.suspend(id, request.reason());
    }

    @PostMapping("/{id}/reinstate")
    public ListingResponse reinstate(@PathVariable String id) {
        return moderationService.reinstate(id);
    }

    @PostMapping(value = "/{id}/reject", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ListingResponse reject(@PathVariable String id, @Valid @RequestBody RejectRequest request) {
        return moderationService.reject(id, request.reason());
    }
}
