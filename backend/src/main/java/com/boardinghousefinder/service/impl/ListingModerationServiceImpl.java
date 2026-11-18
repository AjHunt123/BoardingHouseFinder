package com.boardinghousefinder.service.impl;

import com.boardinghousefinder.dto.ListingResponse;
import com.boardinghousefinder.exception.ConflictException;
import com.boardinghousefinder.exception.NotFoundException;
import com.boardinghousefinder.mapper.ListingViewAssembler;
import com.boardinghousefinder.model.BoardingHouse;
import com.boardinghousefinder.model.ListingStatus;
import com.boardinghousefinder.model.NotificationType;
import com.boardinghousefinder.repository.ListingRepository;
import com.boardinghousefinder.service.ApprovedListingCache;
import com.boardinghousefinder.service.ListingModerationService;
import com.boardinghousefinder.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ListingModerationServiceImpl implements ListingModerationService {

    private final ListingRepository listingRepository;
    private final ListingViewAssembler assembler;
    private final ApprovedListingCache cache;
    private final NotificationService notificationService;

    @Override
    public List<ListingResponse> listByStatus(ListingStatus status) {
        return listingRepository.findByStatus(status).stream()
                .sorted(Comparator.comparing(BoardingHouse::getCreatedAt,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .map(h -> assembler.detail(h, true))
                .toList();
    }

    @Override
    public ListingResponse approve(String listingId) {
        BoardingHouse listing = loadPending(listingId, "approved");
        listing.setStatus(ListingStatus.APPROVED);
        listing.setRejectionReason(null);
        ListingResponse response = save(listing);
        tell(listing, "Listing approved", "Your listing \"" + listing.getName() + "\" is now visible to students.");
        return response;
    }

    @Override
    public ListingResponse reject(String listingId, String reason) {
        BoardingHouse listing = loadPending(listingId, "rejected");
        listing.setStatus(ListingStatus.REJECTED);
        listing.setRejectionReason(reason.trim());
        ListingResponse response = save(listing);
        tell(listing, "Listing rejected", "Your listing \"" + listing.getName() + "\" was rejected. Reason: " + reason.trim());
        return response;
    }

    @Override
    public ListingResponse suspend(String listingId, String reason) {
        BoardingHouse listing = find(listingId);
        if (listing.getStatus() != ListingStatus.APPROVED) {
            throw new ConflictException("Only approved listings can be suspended.");
        }
        listing.setStatus(ListingStatus.SUSPENDED);
        listing.setRejectionReason(reason.trim());
        ListingResponse response = save(listing);
        tell(listing, "Listing suspended", "Your listing \"" + listing.getName() + "\" was suspended. Reason: " + reason.trim());
        return response;
    }

    @Override
    public ListingResponse reinstate(String listingId) {
        BoardingHouse listing = find(listingId);
        if (listing.getStatus() != ListingStatus.SUSPENDED) {
            throw new ConflictException("Only suspended listings can be reinstated.");
        }
        listing.setStatus(ListingStatus.APPROVED);
        listing.setRejectionReason(null);
        ListingResponse response = save(listing);
        tell(listing, "Listing reinstated", "Your listing \"" + listing.getName() + "\" is visible to students again.");
        return response;
    }

    private BoardingHouse find(String listingId) {
        return listingRepository.findById(listingId).orElseThrow(() -> new NotFoundException("Listing not found."));
    }

    /** Best effort: a failed notification must not undo the moderation decision. */
    private void tell(BoardingHouse listing, String title, String message) {
        try {
            notificationService.send(listing.getLandlordId(), NotificationType.LISTING_APPROVAL_RESULT,
                    title, message, listing.getId());
        } catch (RuntimeException e) {
            log.warn("Could not notify landlord about listing {}: {}", listing.getId(), e.getMessage());
        }
    }

    private BoardingHouse loadPending(String listingId, String action) {
        BoardingHouse listing = listingRepository.findById(listingId)
                .orElseThrow(() -> new NotFoundException("Listing not found."));
        if (listing.getStatus() != ListingStatus.PENDING) {
            throw new ConflictException("Only pending listings can be " + action + ".");
        }
        return listing;
    }

    private ListingResponse save(BoardingHouse listing) {
        listing.setUpdatedAt(Instant.now());
        listingRepository.save(listing);
        cache.invalidate();
        return assembler.detail(listing, true);
    }
}
