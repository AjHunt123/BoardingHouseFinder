package com.boardinghousefinder.service.impl;

import com.boardinghousefinder.dto.ListingResponse;
import com.boardinghousefinder.dto.ListingSummaryResponse;
import com.boardinghousefinder.exception.BadRequestException;
import com.boardinghousefinder.exception.NotFoundException;
import com.boardinghousefinder.mapper.ListingMapper;
import com.boardinghousefinder.mapper.ListingViewAssembler;
import com.boardinghousefinder.model.BoardingHouse;
import com.boardinghousefinder.model.ListingStatus;
import com.boardinghousefinder.repository.ListingRepository;
import com.boardinghousefinder.repository.SavedListingRepository;
import com.boardinghousefinder.service.ApprovedListingCache;
import com.boardinghousefinder.service.SavedListingService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SavedListingServiceImpl implements SavedListingService {

    private static final int MAX_COMPARE = 3;

    private final SavedListingRepository savedRepository;
    private final ListingRepository listingRepository;
    private final ApprovedListingCache cache;
    private final ListingMapper mapper;
    private final ListingViewAssembler assembler;

    @Override
    public void save(String studentUid, String listingId) {
        listingRepository.findById(listingId)
                .filter(h -> h.getStatus() == ListingStatus.APPROVED)
                .orElseThrow(() -> new NotFoundException("Listing not found."));
        savedRepository.add(studentUid, listingId);
    }

    @Override
    public void remove(String studentUid, String listingId) {
        savedRepository.remove(studentUid, listingId);
    }

    @Override
    public List<ListingSummaryResponse> list(String studentUid) {
        Set<String> ids = savedRepository.findListingIds(studentUid);
        return cache.get().stream()
                .filter(h -> ids.contains(h.getId()))
                .map(h -> mapper.toSummary(h, null, null))
                .toList();
    }

    @Override
    public List<ListingResponse> compare(List<String> listingIds) {
        List<String> ids = listingIds == null ? List.of() : listingIds.stream().distinct().toList();
        if (ids.isEmpty() || ids.size() > MAX_COMPARE) {
            throw new BadRequestException("Choose between 1 and " + MAX_COMPARE + " listings to compare.");
        }
        Map<String, BoardingHouse> approved = cache.get().stream()
                .collect(Collectors.toMap(BoardingHouse::getId, Function.identity()));
        return ids.stream()
                .map(id -> {
                    BoardingHouse h = approved.get(id);
                    if (h == null) {
                        throw new NotFoundException("Listing not found: " + id);
                    }
                    return assembler.detail(h, false);
                })
                .toList();
    }
}
