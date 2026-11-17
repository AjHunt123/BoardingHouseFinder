package com.boardinghousefinder.controller;

import com.boardinghousefinder.dto.ListingRequest;
import com.boardinghousefinder.dto.ListingResponse;
import com.boardinghousefinder.dto.RoomRequest;
import com.boardinghousefinder.security.AuthenticatedUser;
import com.boardinghousefinder.service.LandlordListingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** A landlord's own listings. The landlord id always comes from the login token, never from the request. */
@RestController
@RequestMapping(value = "/api/landlord/listings", produces = MediaType.APPLICATION_JSON_VALUE)
@PreAuthorize("hasRole('LANDLORD')")
@RequiredArgsConstructor
public class LandlordListingController {

    private final LandlordListingService listingService;

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ListingResponse create(@AuthenticationPrincipal AuthenticatedUser user,
                                  @Valid @RequestBody ListingRequest request) {
        return listingService.create(user.uid(), request);
    }

    @GetMapping
    public List<ListingResponse> listOwn(@AuthenticationPrincipal AuthenticatedUser user) {
        return listingService.listOwn(user.uid());
    }

    @GetMapping("/{id}")
    public ListingResponse get(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable String id) {
        return listingService.getOwn(user.uid(), id);
    }

    /** Replaces the listing's details. Send the complete list of photos and amenities you want to keep. */
    @PutMapping(value = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ListingResponse update(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable String id,
                                  @Valid @RequestBody ListingRequest request) {
        return listingService.update(user.uid(), id, request);
    }

    @PostMapping("/{id}/submit")
    public ListingResponse submit(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable String id) {
        return listingService.submitForApproval(user.uid(), id);
    }

    @PostMapping("/{id}/archive")
    public ListingResponse archive(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable String id) {
        return listingService.archive(user.uid(), id);
    }

    @PostMapping(value = "/{id}/rooms", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ListingResponse addRoom(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable String id,
                                   @Valid @RequestBody RoomRequest request) {
        return listingService.addRoom(user.uid(), id, request);
    }

    @PutMapping(value = "/{id}/rooms/{roomId}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ListingResponse updateRoom(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable String id,
                                      @PathVariable String roomId, @Valid @RequestBody RoomRequest request) {
        return listingService.updateRoom(user.uid(), id, roomId, request);
    }

    @DeleteMapping("/{id}/rooms/{roomId}")
    public ListingResponse deleteRoom(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable String id,
                                      @PathVariable String roomId) {
        return listingService.deleteRoom(user.uid(), id, roomId);
    }
}
