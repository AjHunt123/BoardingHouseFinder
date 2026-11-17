package com.boardinghousefinder.service.impl;

import com.boardinghousefinder.dto.ListingResponse;
import com.boardinghousefinder.exception.ConflictException;
import com.boardinghousefinder.exception.NotFoundException;
import com.boardinghousefinder.mapper.ListingViewAssembler;
import com.boardinghousefinder.model.BoardingHouse;
import com.boardinghousefinder.model.ListingStatus;
import com.boardinghousefinder.repository.ListingRepository;
import com.boardinghousefinder.service.ApprovedListingCache;
import com.boardinghousefinder.service.ListingModerationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ListingModerationServiceImpl implements ListingModerationService {

    private final ListingRepository listingRepository;
    private final ListingViewAssembler assembler;
    private final ApprovedListingCache cache;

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
        return save(listing);
    }

    @Override
    public ListingResponse reject(String listingId, String reason) {
        BoardingHouse listing = loadPending(listingId, "rejected");
        listing.setStatus(ListingStatus.REJECTED);
        listing.setRejectionReason(reason.trim());
        return save(listing);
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
