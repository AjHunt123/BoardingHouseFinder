package com.boardinghousefinder.controller;

import com.boardinghousefinder.dto.ListingResponse;
import com.boardinghousefinder.dto.ListingSummaryResponse;
import com.boardinghousefinder.security.AuthenticatedUser;
import com.boardinghousefinder.service.SavedListingService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Favorites and the side-by-side comparison of up to 3 listings (students only). */
@RestController
@RequestMapping(produces = MediaType.APPLICATION_JSON_VALUE)
@PreAuthorize("hasRole('STUDENT')")
@RequiredArgsConstructor
public class SavedListingController {

    private final SavedListingService savedListingService;

    @GetMapping("/api/saved")
    public List<ListingSummaryResponse> list(@AuthenticationPrincipal AuthenticatedUser user) {
        return savedListingService.list(user.uid());
    }

    @PutMapping("/api/saved/{listingId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void save(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable String listingId) {
        savedListingService.save(user.uid(), listingId);
    }

    @DeleteMapping("/api/saved/{listingId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable String listingId) {
        savedListingService.remove(user.uid(), listingId);
    }

    /** GET /api/compare?ids=listingA,listingB,listingC (1 to 3 approved listings). */
    @GetMapping("/api/compare")
    public List<ListingResponse> compare(@RequestParam List<String> ids) {
        return savedListingService.compare(ids);
    }
}
